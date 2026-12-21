package com.vvdn.ems.event;

import java.time.Instant;

public record EmployeeCreatedEvent(
        Long employeeId,
        String employeeName,
        String email,
        Instant createdAt
) {
}
