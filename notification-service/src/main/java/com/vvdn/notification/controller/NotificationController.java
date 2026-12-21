package com.vvdn.notification.controller;

import com.vvdn.notification.dto.NotificationResponse;
import com.vvdn.notification.dto.WelcomeRequest;
import com.vvdn.notification.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService){
        this.notificationService=notificationService;
    }

    @PostMapping("/welcome")
    public ResponseEntity<NotificationResponse> sendWelcomeMail(@Valid @RequestBody WelcomeRequest req){
        return new ResponseEntity<>(notificationService.sendWelcome(req), HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getNotifications(@RequestParam(required=false) Long employeeId){
        return new ResponseEntity<>(notificationService.display(employeeId),HttpStatus.OK);
    }
}