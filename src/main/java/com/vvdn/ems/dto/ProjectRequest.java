package com.vvdn.ems.dto;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Project creation or update request")
public record ProjectRequest(
        @Schema(description = "Project name", example = "Migration", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Project name cannot be blank")
        String name
) {
}
