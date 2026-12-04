package com.vvdn.ems.dto;

import jakarta.validation.constraints.*;

public record EmployeeRequest(
        @NotBlank(message="Name cannot be blank")
        @Size(max=50,message="Name must have at most 50 characters")
        String name,
        @NotBlank(message="Department cannot be blank")
        @Size(max=50,message="Department must have at most 50 characters")
        String department,
        @NotBlank(message="Email cannot be blank")
        @Email(message="Email must be valid")
        String email,
        @NotNull(message="Salary cannot be blank")
        @PositiveOrZero(message="Salary cannot be negative")
        Double salary
) {}
