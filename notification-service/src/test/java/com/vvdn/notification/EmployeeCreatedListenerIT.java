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
                new EmployeeCreatedEvent(42L, "Asha", "asha@example.com", Instant.now()));
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(repository.findByEmployeeIdOrderByIdDesc(42L)).hasSize(1));
    }
}