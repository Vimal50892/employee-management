package com.vvdn.ems.dto;

public record EmployeeResponse(
        Long id,
        String name,
        String department,
        Double salary
) {}
