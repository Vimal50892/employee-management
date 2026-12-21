package com.vvdn.ems.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Department creation or update request")
public record DepartmentRequest(
        @Schema(description = "Department name", example = "Engineering", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message="Department name cannot be blank")
        String name,
        @Schema(description = "Required on PUT. Omit on POST.", example = "0")
        @NotNull(groups = Update.class)
        @PositiveOrZero
        Long version
) {
}
