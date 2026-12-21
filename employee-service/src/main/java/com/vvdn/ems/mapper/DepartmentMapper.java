package com.vvdn.ems.mapper;

import com.vvdn.ems.dto.DepartmentRequest;
import com.vvdn.ems.dto.DepartmentResponse;
import com.vvdn.ems.model.Department;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel="spring")
public interface DepartmentMapper {
    DepartmentResponse entityToResponse(Department department);
    List<DepartmentResponse> toResponses(List<Department> departments);
    @Mapping(target = "id", ignore = true)
    Department requestToEntity(DepartmentRequest department);
    @Mapping(target = "id", ignore = true)
    void updateEntity(DepartmentRequest departmentRequest,@MappingTarget Department department);
}
