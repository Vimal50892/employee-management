package com.vvdn.notification;

import com.vvdn.notification.config.RabbitConfig;
import com.vvdn.notification.event.EmployeeCreatedEvent;
import com.vvdn.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.testcontainers.shaded.org.awaitility.Awaitility.await;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class EmployeeCreatedListenerIT {
    @Autowired
    RabbitTemplate rabbitTemplate;
    @Autowired
    NotificationRepository repository;
    @Test
    void eventBecomesNotification() {
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE,
                RabbitConfig.ROUTING_KEY,
                Map.of("employeeId", 42L, "employeeName", "Asha",
                        "email", "asha@example.com", "createdAt", Instant.now()));
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(repository.findByEmployeeIdOrderByIdDesc(42L)).singleElement().satisfies(row -> {
                    assertThat(row.getRecipient()).isEqualTo("asha@example.com");
                    assertThat(row.getMessage()).isEqualTo("Welcome to the company, Asha!");
                    assertThat(row.getType()).isEqualTo("WELCOME");
                }));
    }

    @Test
    void duplicateEventCreatesOnlyOneNotification() {
        var event = new EmployeeCreatedEvent(43L, "Asha", "asha@example.com", Instant.now());
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event);
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event);

        await().during(Duration.ofSeconds(1)).atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(repository.findByEmployeeIdOrderByIdDesc(event.employeeId())).hasSize(1));
    }

    @Test
    void eventWithNullEmailIsDeadLettered() {
        var event = new EmployeeCreatedEvent(44L, "Asha", null, Instant.now());
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event);

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(rabbitTemplate.receive(RabbitConfig.DLQ)).isNotNull());
    }
}
