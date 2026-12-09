package com.vvdn.ems.exception;

import java.time.Instant;
import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Error details returned by the API")
public record ErrorResponse(
        @Schema(description = "Time the error occurred")
        Instant timeStamp,
        @Schema(description = "HTTP status code", example = "404")
        int status,
        @Schema(description = "HTTP error name", example = "Not Found")
        String error,
        @Schema(description = "Details about the error")
        String message,
        @Schema(description = "Request path", example = "/api/departments/1")
        String path,
        @Schema(description = "Validation errors keyed by field name")
        Map<String,String> fieldErrors
) {
}
