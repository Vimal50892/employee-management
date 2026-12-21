package com.vvdn.notification.event;

import java.time.Instant;

public record EmployeeCreatedEvent(
        Long employeeId,
        String name,
        String email,
        Instant createdAt
) {
}
