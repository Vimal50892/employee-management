package com.vvdn.ems.mapper;

import com.vvdn.ems.dto.DepartmentRequest;
import com.vvdn.ems.dto.DepartmentResponse;
import com.vvdn.ems.model.Department;
import com.vvdn.ems.model.Employee;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel="spring")
public interface DepartmentMapper {
    DepartmentResponse entityToResponse(Department department);
    List<DepartmentResponse> toResponses(List<Department> departments);
    Department requestToEntity(DepartmentRequest department);
    void updateEntity(DepartmentRequest departmentRequest,@MappingTarget Department department);
}
