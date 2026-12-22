package com.vvdn.notification.dto;

import com.vvdn.notification.model.Notification;

import java.time.Instant;

public record NotificationResponse(Long id, Long employeeId, String recipient, Notification.Status status, Instant createdAt) {
    public static NotificationResponse from(Notification n){
        return new NotificationResponse(n.getId(),n.getEmployeeId(),n.getRecipient(),n.getStatus(),n.getCreatedAt());
    }
}