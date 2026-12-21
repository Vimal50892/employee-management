package com.vvdn.ems.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

@Schema(description = "Employee details")
public record EmployeeResponse(
        @Schema(description = "Employee ID", example = "1")
        Long id,
        @Schema(description = "Employee name", example = "Alex Smith")
        String name,
        @Schema(description = "ID of the employee's department", example = "1")
        Long departmentId,
        @Schema(description = "Name of the employee's department", example = "Engineering")
        String departmentName,
        @Schema(description = "Employee email address", example = "alex@example.com")
        String email,
        @Schema(description = "Names of projects assigned to the employee", example = "[\"Migration\", \"Reporting\"]")
        List<String> projectNames,
        @Schema(description = "Employee salary", example = "75000.0")
        Double salary,
        List<Long> projectIds,
        @Schema(description = "Current version for optimistic locking", example = "0")
        Long version,
        Instant createdAt,
        String createdBy,
        Instant updatedAt,
        String updatedBy
) {
}
