package com.vvdn.notification.event;

import com.vvdn.notification.config.RabbitConfig;
import com.vvdn.notification.dto.WelcomeRequest;
import com.vvdn.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.amqp.rabbit.annotation.RabbitListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmployeeCreatedListener {
    private final NotificationService notificationService;
    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void onEmployeeCreated(EmployeeCreatedEvent event) {
        log.info("Received employee.created for employee {}", event.employeeId());
        notificationService.sendWelcome(new WelcomeRequest(event.employeeId(), event.name(), event.email()));
    }
}
