package com.vvdn.ems.mapper;

import com.vvdn.ems.dto.EmployeeRequest;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.model.Employee;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

import java.util.List;
import java.util.Optional;

@Mapper(componentModel="spring")
public interface EmployeeMapper {
    EmployeeResponse toResponse(Employee employee);
    Employee toEntity(EmployeeRequest employeeRequest);
    Employee ResponsetoEntity(EmployeeResponse employeeResponse);
    List<EmployeeResponse> toResponses(List<Employee> employee);
    void updateEntity(EmployeeRequest employeeRequest,@MappingTarget Employee employee);
}
