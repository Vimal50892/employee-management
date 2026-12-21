package com.vvdn.notification.service;

import com.vvdn.notification.dto.NotificationResponse;
import com.vvdn.notification.dto.WelcomeRequest;
import com.vvdn.notification.model.Notification;
import com.vvdn.notification.repository.NotificationRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    NotificationService(NotificationRepository notificationRepository){
        this.notificationRepository=notificationRepository;
    }

    public NotificationResponse sendWelcome(WelcomeRequest req){
        Notification n=new Notification();
        n.setEmployeeId(req.employeeId());
        n.setRecipient(req.email());
        n.setMessage("Welcome to the company, "+req.name()+"!");
        n.setType("WELCOME");
        Notification saved=notificationRepository.saveAndFlush(n);
        log.info("EMAIL to {}: {}", saved.getRecipient(), saved.getMessage());
        return NotificationResponse.from(notificationRepository.findById(saved.getId()).orElseThrow());
    }

    public List<NotificationResponse> display(Long employeeId){
        List<Notification> rows=(employeeId == null)
                ? notificationRepository.findTop50ByOrderByIdDesc()
                : notificationRepository.findByEmployeeIdOrderByIdDesc(employeeId);
        return rows.stream().map(NotificationResponse::from).toList();
    }
}
