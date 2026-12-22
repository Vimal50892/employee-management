package com.vvdn.notification.event;

import com.vvdn.notification.config.RabbitConfig;
import com.vvdn.notification.dto.WelcomeRequest;
import com.vvdn.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.amqp.rabbit.annotation.RabbitListener;

@Component
@RequiredArgsConstructor
public class EmployeeCreatedListener {
    private final NotificationService notificationService;
    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void onEmployeeCreated(EmployeeCreatedEvent event) {
        notificationService.sendWelcome(new WelcomeRequest(event.employeeId(), event.name(), event.email()));
    }
}
