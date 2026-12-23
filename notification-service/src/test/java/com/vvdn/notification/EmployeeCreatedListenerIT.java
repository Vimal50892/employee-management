package com.vvdn.notification;

import com.vvdn.notification.config.RabbitConfig;
import com.vvdn.notification.event.EmployeeCreatedEvent;
import com.vvdn.notification.model.Notification.Status;
import com.vvdn.notification.repository.NotificationRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailParseException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.testcontainers.shaded.org.awaitility.Awaitility.await;

@SpringBootTest(properties = {"SMTP_USERNAME=sender@example.org", "SMTP_PASSWORD=test",
        "spring.rabbitmq.listener.simple.retry.initial-interval=50ms", "JWT_SECRET=" + EmployeeCreatedListenerIT.SECRET})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class EmployeeCreatedListenerIT {
    @MockitoBean JavaMailSenderImpl mail;
    @Autowired
    RabbitTemplate rabbitTemplate;
    @Autowired
    NotificationRepository repository;
    @Test
    void transientMailFailureIsRetried() {
        doThrow(new MailSendException("temporary")).doNothing().when(mail).send(any(SimpleMailMessage.class));
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE,
                RabbitConfig.ROUTING_KEY,
                Map.of("employeeId", 42L, "employeeName", "Asha",
                        "email", "asha@example.com", "createdAt", Instant.now()));
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(repository.findByEmployeeIdOrderByIdDesc(42L)).singleElement().satisfies(row -> {
                    assertThat(row.getRecipient()).isEqualTo("asha@example.com");
                    assertThat(row.getStatus()).isEqualTo(Status.SENT);
                    assertThat(row.getType()).isEqualTo("WELCOME");
                }));
        verify(mail, times(2)).send(any(SimpleMailMessage.class));
    }

    @Test
    void duplicateEventCreatesOnlyOneNotification() {
        var event = new EmployeeCreatedEvent(43L, "Asha", "asha@example.com", Instant.now());
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event);
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event);

        await().during(Duration.ofSeconds(1)).atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(repository.findByEmployeeIdOrderByIdDesc(event.employeeId())).singleElement()
                        .satisfies(row -> assertThat(row.getStatus()).isEqualTo(Status.SENT)));
        verify(mail).send(any(SimpleMailMessage.class));
    }

    @Test
    void eventWithNullEmailIsDeadLettered() {
        var event = new EmployeeCreatedEvent(44L, "Asha", null, Instant.now());
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event);

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(rabbitTemplate.receive(RabbitConfig.DLQ)).isNotNull());
    }

    static final String SECRET = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
    private static final String REPLAY = "/api/notifications/dlq/replay";
    @Autowired MockMvc http;
    @Autowired AmqpAdmin admin;
    @Autowired @Qualifier("employeeCreatedBinding") Binding binding;

    private String bearer(String role) {
        return "Bearer " + Jwts.builder().subject("tester").claim("role", role)
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET))).compact();
    }

    private EmployeeCreatedEvent event(long id) {
        return new EmployeeCreatedEvent(id, "Asha", "asha@example.com", Instant.now());
    }

    private void awaitDeadLetters(int count) {
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(admin.getQueueInfo(RabbitConfig.DLQ).getMessageCount()).isEqualTo(count));
    }

    @Test
    void permanentMailFailuresAreAttemptedOnceEach() {
        doThrow(new MailAuthenticationException("credentials"))
                .doThrow(new MailParseException("malformed")).when(mail).send(any(SimpleMailMessage.class));
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event(45));
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event(46));
        awaitDeadLetters(2);
        verify(mail, times(2)).send(any(SimpleMailMessage.class));
        admin.purgeQueue(RabbitConfig.DLQ, false);
    }

    @Test
    void exhaustedRetriesCanBeReplayedAfterRecovery() throws Exception {
        doThrow(new MailSendException("timeout")).when(mail).send(any(SimpleMailMessage.class));
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event(47));
        awaitDeadLetters(1);
        verify(mail, times(4)).send(any(SimpleMailMessage.class));
        reset(mail);
        http.perform(post(REPLAY).header("Authorization", bearer("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.replayed").value(1));
        awaitSent(47);
        awaitDeadLetters(0);
        verify(mail).send(any(SimpleMailMessage.class));
    }

    private void awaitSent(long id) {
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(repository.findByEmployeeIdOrderByIdDesc(id)).singleElement()
                        .satisfies(row -> assertThat(row.getStatus()).isEqualTo(Status.SENT)));
    }

    @Test
    void unroutablePublicationRetainsOriginal() throws Exception {
        var original = rabbitTemplate.getMessageConverter().toMessage(event(48), new org.springframework.amqp.core.MessageProperties());
        rabbitTemplate.send(RabbitConfig.DLQ, original);
        awaitDeadLetters(1);
        admin.removeBinding(binding);
        try {
            http.perform(post(REPLAY).header("Authorization", bearer("ADMIN")))
                    .andExpect(status().isServiceUnavailable());
            awaitDeadLetters(1);
            assertThat(rabbitTemplate.receive(RabbitConfig.DLQ).getBody()).isEqualTo(original.getBody());
        } finally {
            admin.declareBinding(binding);
        }
    }

    @Test
    void replaySkipsSentEmployeeAndRespectsLimit() throws Exception {
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event(49));
        awaitSent(49);
        rabbitTemplate.convertAndSend(RabbitConfig.DLQ, event(49));
        rabbitTemplate.convertAndSend(RabbitConfig.DLQ, event(50));
        awaitDeadLetters(2);
        http.perform(post(REPLAY).param("limit", "1").header("Authorization", bearer("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.replayed").value(1));
        awaitDeadLetters(1);
        http.perform(post(REPLAY).header("Authorization", bearer("ADMIN"))).andExpect(status().isOk());
        awaitSent(50);
        verify(mail, times(2)).send(any(SimpleMailMessage.class));
    }

    @Test
    void onlyAdminsCanReplayBoundedBatches() throws Exception {
        http.perform(post(REPLAY)).andExpect(status().isUnauthorized());
        http.perform(post(REPLAY).header("Authorization", bearer("USER"))).andExpect(status().isForbidden());
        http.perform(post(REPLAY).param("limit", "101").header("Authorization", bearer("ADMIN")))
                .andExpect(status().isBadRequest());
    }
}
