package com.vvdn.notification.service;

import com.vvdn.notification.dto.NotificationResponse;
import com.vvdn.notification.dto.WelcomeRequest;
import com.vvdn.notification.model.Notification;
import com.vvdn.notification.repository.NotificationRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.Valid;
import com.vvdn.notification.model.Notification.Status;

import java.util.List;

@Slf4j
@Service
@Validated
public class NotificationService {

    private static final String WELCOME = "WELCOME";
    private final NotificationRepository notificationRepository;
    private final JavaMailSender javaMailSender;
    private final String sender;

    NotificationService(NotificationRepository notificationRepository, JavaMailSender javaMailSender,
                        @Value("${spring.mail.username}") String sender) {
        this.notificationRepository = notificationRepository;
        this.javaMailSender = javaMailSender;
        this.sender = sender;
    }

    // Keep the row locked across SMTP so concurrent deliveries cannot both send.
    // Commit FAILED before propagating the exception to RabbitMQ for retry.
    @Transactional(noRollbackFor = MailException.class)
    public void sendWelcome(@Valid WelcomeRequest req) {
        notificationRepository.insertIfAbsent(req.employeeId(), req.email(), WELCOME);
        Notification row = notificationRepository.findByEmployeeIdAndType(req.employeeId(), WELCOME);
        if (row.getStatus() == Status.SENT || row.getStatus() == Status.RECORDED) {
            return;
        }

        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(sender);
        mail.setTo(row.getRecipient());
        mail.setSubject("Welcome " + req.name());
        mail.setText("Welcome to the company, " + req.name() + "!");
        try {
            javaMailSender.send(mail);
            row.setStatus(Status.SENT);
            log.info("SMTP accepted notification {}", row.getId());
        } catch (MailException failure) {
            row.setStatus(Status.FAILED);
            throw failure;
        }
    }

    public List<NotificationResponse> display(Long employeeId){
        List<Notification> rows=(employeeId == null)
                ? notificationRepository.findTop50ByOrderByIdDesc()
                : notificationRepository.findByEmployeeIdOrderByIdDesc(employeeId);
        return rows.stream().map(NotificationResponse::from).toList();
    }
}
