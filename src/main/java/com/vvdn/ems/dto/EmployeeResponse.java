package com.vvdn.ems.dto;

import java.util.List;

public record EmployeeResponse(
        Long id,
        String name,
        Long departmentId,
        String departmentName,
        String email,
        List<String> projectNames,
        Double salary
) {}
