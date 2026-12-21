package com.vvdn.notification.event;

import com.vvdn.notification.config.RabbitConfig;
import com.vvdn.notification.dto.WelcomeRequest;
import com.vvdn.notification.repository.NotificationRepository;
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
    private final NotificationRepository notificationRepository;
    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void onEmployeeCreated(EmployeeCreatedEvent event) {
        if (notificationRepository.existsByEmployeeIdAndType(event.employeeId(),"WELCOME")) {
            log.info("Welcome for employee {} already sent, skipping duplicate",
                    event.employeeId());
            return;
        }
        notificationService.sendWelcome(new WelcomeRequest(event.employeeId(), event.name(), event.email()));
    }
}
