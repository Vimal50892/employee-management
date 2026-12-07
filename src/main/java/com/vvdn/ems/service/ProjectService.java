package com.vvdn.ems.service;

import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.dto.ProjectRequest;
import com.vvdn.ems.dto.ProjectResponse;
import com.vvdn.ems.exception.InvalidOperationException;
import com.vvdn.ems.exception.ResourceNotFoundException;
import com.vvdn.ems.mapper.EmployeeMapper;
import com.vvdn.ems.mapper.ProjectMapper;
import com.vvdn.ems.model.Employee;
import com.vvdn.ems.model.Projects;
import com.vvdn.ems.repository.EmployeeRepository;
import com.vvdn.ems.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProjectService {
    private final ProjectRepository projectRepository;
    private final EmployeeRepository employeeRepository;
    private final ProjectMapper projectMapper;
    private final EmployeeMapper employeeMapper;

    public ProjectService(ProjectRepository projectRepository, EmployeeRepository employeeRepository,
                          ProjectMapper projectMapper, EmployeeMapper employeeMapper) {
        this.projectRepository = projectRepository;
        this.employeeRepository = employeeRepository;
        this.projectMapper = projectMapper;
        this.employeeMapper = employeeMapper;
    }

    public List<ProjectResponse> findAll() {
        return projectMapper.toResponses(projectRepository.findAll());
    }

    public ProjectResponse findById(Long id) {
        return projectMapper.toResponse(findProject(id));
    }

    @Transactional
    public ProjectResponse create(ProjectRequest request) {
        return projectMapper.toResponse(projectRepository.save(projectMapper.toEntity(request)));
    }

    @Transactional
    public ProjectResponse update(Long id, ProjectRequest request) {
        Projects project = findProject(id);
        projectMapper.updateEntity(request, project);
        return projectMapper.toResponse(projectRepository.save(project));
    }

    @Transactional
    public void delete(Long id) {
        Projects project = findProject(id);
        if (!project.getEmployees().isEmpty()) {
            throw new InvalidOperationException("Cannot delete a project while employees are assigned to it");
        }
        projectRepository.delete(project);
    }

    @Transactional
    public EmployeeResponse assignEmployee(Long employeeId, Long projectId) {
        Employee employee = findEmployee(employeeId);
        Projects project = findProject(projectId);
        employee.getProjects().add(project);
        return employeeMapper.toResponse(employee);
    }

    @Transactional
    public EmployeeResponse removeEmployee(Long employeeId, Long projectId) {
        Employee employee = findEmployee(employeeId);
        Projects project = findProject(projectId);
        employee.getProjects().remove(project);
        return employeeMapper.toResponse(employee);
    }

    private Projects findProject(Long id) {
        return projectRepository.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Project not found with ID:" + id));
    }

    private Employee findEmployee(Long id) {
        return employeeRepository.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Employee not found with ID:" + id));
    }
}
