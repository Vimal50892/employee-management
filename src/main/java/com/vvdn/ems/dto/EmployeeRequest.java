package com.vvdn.ems.dto;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Employee creation or update request")
public record EmployeeRequest(
        @Schema(description = "Employee name", example = "Alex Smith", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message="Name cannot be blank")
        String name,
        @Schema(description = "Employee email address", example = "alex@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message="Email cannot be blank")
        @Email(message="Email must be valid")
        String email,
        @Schema(description = "ID of the employee's department", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message="Department ID cannot be null")
        @PositiveOrZero(message="Department ID cannot be negative")
        Long departmentId,
        @Schema(description = "Employee salary", example = "75000.0", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message="Salary cannot be blank")
        @PositiveOrZero(message="Salary cannot be negative")
        Double salary,
        @Schema(description = "IDs of projects assigned to the employee", example = "[1, 2]")
        List<@NotNull @Positive Long> projectIds,
        @Schema(description = "Required on PUT. Omit on POST.", example = "0")
        @NotNull(groups = Update.class)
        @PositiveOrZero
        Long version
) {
}
