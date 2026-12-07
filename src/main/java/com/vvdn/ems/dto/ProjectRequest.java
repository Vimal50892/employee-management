package com.vvdn.ems.dto;

import jakarta.validation.constraints.NotBlank;

public record ProjectRequest(
        @NotBlank(message = "Project name cannot be blank")
        String name
) {
}
