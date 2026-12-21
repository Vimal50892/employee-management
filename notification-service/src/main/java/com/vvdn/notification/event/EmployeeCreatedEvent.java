package com.vvdn.notification.event;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.time.Instant;

public record EmployeeCreatedEvent(
        Long employeeId,
        @JsonAlias("employeeName") String name,
        String email,
        Instant createdAt
) {
}
