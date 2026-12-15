package com.vvdn.ems.mapper;

import com.vvdn.ems.dto.ProjectRequest;
import com.vvdn.ems.dto.ProjectResponse;
import com.vvdn.ems.model.Projects;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ProjectMapper {
    ProjectResponse toResponse(Projects project);
    List<ProjectResponse> toResponses(List<Projects> projects);
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "employees", ignore = true)
    Projects toEntity(ProjectRequest request);
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "employees", ignore = true)
    void updateEntity(ProjectRequest request, @MappingTarget Projects project);
}
