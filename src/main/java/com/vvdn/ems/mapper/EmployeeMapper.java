package com.vvdn.ems.mapper;

import com.vvdn.ems.dto.EmployeeRequest;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.model.Employee;
import com.vvdn.ems.model.Projects;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;
import java.util.Set;

@Mapper(componentModel="spring")
public interface EmployeeMapper {
    @Mapping(target = "departmentId", source = "department.id")
    @Mapping(target = "departmentName", source = "department.name")
    @Mapping(target = "projectNames", source = "projects")
    @Mapping(target = "projectIds", source = "projects")
    EmployeeResponse toResponse(Employee employee);
    @Mapping(target = "department", ignore = true)
    @Mapping(target = "projects", ignore = true)
    @Mapping(target = "id", ignore = true)
    Employee toEntity(EmployeeRequest employeeRequest);
    List<EmployeeResponse> toResponses(List<Employee> employee);
    @Mapping(target = "department", ignore = true)
    @Mapping(target = "projects", ignore = true)
    @Mapping(target = "id", ignore = true)
    void updateEntity(EmployeeRequest employeeRequest,@MappingTarget Employee employee);
    default List<Long> toProjectIds(Set<Projects> projects) {
        return projects.stream().map(Projects::getId).toList();
    }

    default List<String> toProjectNames(Set<Projects> projects) {
        return projects.stream().map(Projects::getName).toList();
    }
}
