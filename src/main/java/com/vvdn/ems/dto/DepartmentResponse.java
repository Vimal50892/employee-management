package com.vvdn.ems.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Department details")
public record DepartmentResponse(
        @Schema(description = "Department ID", example = "1")
        Long id,
        @Schema(description = "Department name", example = "Engineering")
        String name
) {
}
