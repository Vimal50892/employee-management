package com.vvdn.ems.event;

import com.vvdn.ems.config.RabbitConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmployeeEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @TransactionalEventListener(phase= TransactionPhase.AFTER_COMMIT)
    public void onEmployeeCreated(EmployeeCreatedEvent event){
        rabbitTemplate.convertAndSend(
                RabbitConfig.EXCHANGE,
                RabbitConfig.EMPLOYEE_CREATED_KEY,
                event
        );
        log.info("Published employee.created for employee {}", event.employeeId());
    }
}
