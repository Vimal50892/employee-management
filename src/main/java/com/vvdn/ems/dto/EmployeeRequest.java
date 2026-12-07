package com.vvdn.ems.dto;

import jakarta.validation.constraints.*;

public record EmployeeRequest(
        @NotBlank(message="Name cannot be blank")
        String name,
        @NotBlank(message="Email cannot be blank")
        @Email(message="Email must be valid")
        String email,
        @NotNull(message="Department ID cannot be null")
        @PositiveOrZero(message="Department ID cannot be negative")
        Long departmentId,
        @NotNull(message="Salary cannot be blank")
        @PositiveOrZero(message="Salary cannot be negative")
        Double salary
) {}
