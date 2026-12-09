package com.vvdn.ems.dto;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Department creation or update request")
public record DepartmentRequest(
        @Schema(description = "Department name", example = "Engineering", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message="Department name cannot be blank")
        String name
) {
}
