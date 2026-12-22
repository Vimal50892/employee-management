package com.vvdn.notification;

import com.vvdn.notification.model.Notification.Status;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.mockito.Mockito.*;

import com.vvdn.notification.dto.NotificationResponse;
import org.junit.jupiter.api.*;
import com.vvdn.notification.service.NotificationService;
import com.vvdn.notification.dto.WelcomeRequest;
import org.mockito.ArgumentCaptor;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"SMTP_USERNAME=sender@example.org", "SMTP_PASSWORD=test", "spring.rabbitmq.listener.simple.auto-startup=false"})
@AutoConfigureMockMvc
class NotificationHistoryTest {
    @MockitoBean JavaMailSenderImpl mail;
    static final String HISTORY = "/api/notifications";

    @TestConfiguration(proxyBeanMethods = false)
    static class Infrastructure {
        @Bean @ServiceConnection
        PostgreSQLContainer database() {
            return new PostgreSQLContainer("postgres:18.6");
        }
    }

    @Autowired NotificationService service;
    @Autowired MockMvc http;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate sql;

    @BeforeEach
    void reset() {
        sql.execute("truncate notification");
    }

    NotificationResponse[] history(String query) throws Exception {
        var result = http.perform(get(HISTORY + query)).andExpect(status().isOk()).andReturn();
        return json.readValue(result.getResponse().getContentAsByteArray(), NotificationResponse[].class);
    }

    @Test
    void welcomeRoundTripsThroughPostgres() throws Exception {
        assertThat(history("")).isEmpty();
        var request = new WelcomeRequest(17L, "Zoë", "z@example.org");
        doThrow(new MailSendException("offline")).doNothing().when(mail).send(any(SimpleMailMessage.class));
        assertThatThrownBy(() -> service.sendWelcome(request)).isInstanceOf(MailSendException.class);
        var failed = history("")[0];
        assertThat(failed.status()).isEqualTo(Status.FAILED);
        service.sendWelcome(request);
        service.sendWelcome(request);
        var messages = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, times(2)).send(messages.capture());
        var sent = messages.getValue();
        assertThat(sent.getFrom()).isEqualTo("sender@example.org");
        assertThat(sent.getTo()).containsExactly("z@example.org");
        assertThat(sent.getSubject()).isEqualTo("Welcome Zoë");
        assertThat(sent.getText()).isEqualTo("Welcome to the company, Zoë!");
        var saved = history("")[0];
        assertThat(saved.id()).isEqualTo(failed.id());
        assertThat(saved.status()).isEqualTo(Status.SENT);
        assertThat(saved.id()).isPositive();
        assertThat(saved.createdAt()).isNotNull();
        assertThat(saved.employeeId()).isEqualTo(17L);
        assertThat(saved.recipient()).isEqualTo("z@example.org");
        assertThat(history("")).containsExactly(saved);
        assertThat(history("?employeeId=17")).containsExactly(saved);
        assertThat(history("?employeeId=18")).isEmpty();
    }

    @Test
    void onlyGlobalFeedIsBoundedAndBothFeedsAreNewestFirst() throws Exception {
        sql.update("""
            insert into notification(employee_id, recipient, type)
            select case when i % 2 = 0 then 7 else 8 end, i::text || '@example.org', 'TEST_' || i
            from generate_series(1, 104) as series(i) order by series.i
            """);
        var global = history("");
        var personal = history("?employeeId=7");
        assertThat(global).hasSize(50);
        assertThat(personal).hasSize(52);
        for (int i = 0; i < global.length; i++) {
            assertThat(global[i].recipient()).isEqualTo((104 - i) + "@example.org");
        }
        for (int i = 0; i < personal.length; i++) {
            assertThat(personal[i].employeeId()).isEqualTo(7L);
            assertThat(personal[i].recipient()).isEqualTo((104 - 2 * i) + "@example.org");
        }
    }

    @Test
    void anonymousHttpCannotSendMail() throws Exception {
        http.perform(post(HISTORY + "/welcome")).andExpect(status().isNotFound());
        verifyNoInteractions(mail);
        assertThat(history("")).isEmpty();
    }

    @Test
    void invalidFilterDoesNotFallBackToGlobalFeed() throws Exception {
        http.perform(get(HISTORY + "?employeeId=abc")).andExpect(status().isBadRequest());
    }
}
