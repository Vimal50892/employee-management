package com.vvdn.notification.controller;

import com.vvdn.notification.dto.NotificationResponse;
import com.vvdn.notification.service.NotificationService;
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

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getNotifications(@RequestParam(required=false) Long employeeId){
        return ResponseEntity.ok(notificationService.display(employeeId));
    }
}