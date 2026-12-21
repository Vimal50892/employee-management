package com.vvdn.notification.dto;

import com.vvdn.notification.model.Notification;

import java.time.Instant;

public record NotificationResponse(Long id, Long employeeId, String recipient, String message, Instant createdAt) {
    public static NotificationResponse from(Notification n){
        return new NotificationResponse(n.getId(),n.getEmployeeId(),n.getRecipient(),n.getMessage(),n.getCreatedAt());
    }
}