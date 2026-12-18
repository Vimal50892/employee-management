package com.vvdn.ems.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Project details")
public record ProjectResponse(
        @Schema(description = "Project ID", example = "1") Long id,
        @Schema(description = "Project name", example = "Migration") String name,
        @Schema(description = "Current version for optimistic locking", example = "0")
        Long version
) {
}
