package com.vvdn.notification;

import com.vvdn.notification.dto.NotificationResponse;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

@SpringBootTest
@AutoConfigureMockMvc
class NotificationHistoryTest {
    static final String HISTORY = "/api/notifications";

    @TestConfiguration(proxyBeanMethods = false)
    static class Infrastructure {
        @Bean @ServiceConnection
        PostgreSQLContainer database() {
            return new PostgreSQLContainer("postgres:18.6");
        }
    }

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
        var result = http.perform(post(HISTORY + "/welcome").contentType("application/json")
                .content("""
                    {"name":"Zoë","email":"z@example.org","employeeId":17}
                    """)).andExpect(status().isCreated()).andReturn();
        var saved = json.readValue(result.getResponse().getContentAsByteArray(), NotificationResponse.class);
        assertThat(saved.id()).isPositive();
        assertThat(saved.createdAt()).isNotNull();
        assertThat(saved.employeeId()).isEqualTo(17L);
        assertThat(saved.recipient()).isEqualTo("z@example.org");
        assertThat(saved.message()).isEqualTo("Welcome to the company, Zoë!");
        assertThat(history("")).containsExactly(saved);
        assertThat(history("?employeeId=17")).containsExactly(saved);
        assertThat(history("?employeeId=18")).isEmpty();
    }

    @Test
    void onlyGlobalFeedIsBoundedAndBothFeedsAreNewestFirst() throws Exception {
        sql.update("""
            insert into notification(employee_id, recipient, message, type)
            select case when i % 2 = 0 then 7 else 8 end, 'a@example.org', i::text, 'TEST_' || i
            from generate_series(1, 104) as series(i) order by series.i
            """);
        var global = history("");
        var personal = history("?employeeId=7");
        assertThat(global).hasSize(50);
        assertThat(personal).hasSize(52);
        for (int i = 0; i < global.length; i++) {
            assertThat(global[i].message()).isEqualTo(String.valueOf(104 - i));
        }
        for (int i = 0; i < personal.length; i++) {
            assertThat(personal[i].employeeId()).isEqualTo(7L);
            assertThat(personal[i].message()).isEqualTo(String.valueOf(104 - 2 * i));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "{}", """
        {"name":"Sam","email":"s@example.org"}
        """, """
        {"employeeId":1,"name":" ","email":"s@example.org"}
        """, """
        {"employeeId":1,"name":"Sam","email":"bad"}
        """, """
        {"employeeId":1,"name":"Sam","email":""}
        """})
    void invalidWelcomeNeverWrites(String body) throws Exception {
        http.perform(post(HISTORY + "/welcome").contentType("application/json").content(body))
                .andExpect(status().isBadRequest());
        assertThat(history("")).isEmpty();
    }

    @Test
    void invalidFilterDoesNotFallBackToGlobalFeed() throws Exception {
        http.perform(get(HISTORY + "?employeeId=abc")).andExpect(status().isBadRequest());
    }
}
