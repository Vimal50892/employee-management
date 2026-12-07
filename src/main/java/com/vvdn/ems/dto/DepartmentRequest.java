package com.vvdn.ems.dto;

import jakarta.validation.constraints.NotBlank;

public record DepartmentRequest(
        @NotBlank(message="Department name cannot be blank")
        String name
) {
}
