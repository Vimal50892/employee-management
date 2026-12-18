package com.vvdn.ems;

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
import com.vvdn.ems.service.ProjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {
    @Mock ProjectRepository projects;
    @Mock EmployeeRepository employees;
    @Mock ProjectMapper projectMapper;
    @Mock EmployeeMapper employeeMapper;
    @InjectMocks ProjectService service;
    Projects project;
    ProjectRequest request;
    ProjectResponse response;

    @BeforeEach void setUp() {
        project = new Projects("Migration"); org.springframework.test.util.ReflectionTestUtils.setField(project, "version", 0L);
        project.setId(2L);
        request = new ProjectRequest("Migration", 0L); response = new ProjectResponse(2L, "Migration", 0L);
    }

    @Test void findAll_mapsProjects() {
        when(projects.findAll()).thenReturn(List.of(project));
        when(projectMapper.toResponses(List.of(project))).thenReturn(List.of(response));
        assertThat(service.findAll()).containsExactly(response);
    }

    @Test void findById_returnsProject() {
        when(projects.findById(2L)).thenReturn(Optional.of(project));
        when(projectMapper.toResponse(project)).thenReturn(response);
        assertThat(service.findById(2L)).isEqualTo(response);
    }

    @Test void findById_throwsWhenMissing() {
        when(projects.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.findById(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test void create_savesProject() {
        when(projectMapper.toEntity(request)).thenReturn(project);
        when(projects.save(project)).thenReturn(project);
        when(projectMapper.toResponse(project)).thenReturn(response);
        assertThat(service.create(request)).isEqualTo(response);
    }

    @Test void update_updatesExistingProject() {
        when(projects.findById(2L)).thenReturn(Optional.of(project));
        when(projects.saveAndFlush(project)).thenReturn(project);
        when(projectMapper.toResponse(project)).thenReturn(response);
        assertThat(service.update(2L, request)).isEqualTo(response);
        verify(projectMapper).updateEntity(request, project);
    }

    @Test void delete_removesUnusedProject() {
        when(projects.findById(2L)).thenReturn(Optional.of(project));
        service.delete(2L);
        verify(projects).delete(project);
    }

    @Test void delete_rejectsProjectWithEmployees() {
        Employee employee = new Employee(); employee.getProjects().add(project);
        project.getEmployees().add(employee);
        when(projects.findById(2L)).thenReturn(Optional.of(project));
        assertThatThrownBy(() -> service.delete(2L)).isInstanceOf(InvalidOperationException.class);
        verify(projects, never()).delete(any());
    }

    @Test void assignEmployee_addsProjectToEmployee() {
        Employee employee = new Employee();
        EmployeeResponse employeeResponse = new EmployeeResponse(1L, "Asha", 1L, "Eng", "asha@example.com", List.of("Migration"), 1D, java.util.List.of(), 0L, null, null, null, null);
        when(employees.findById(1L)).thenReturn(Optional.of(employee));
        when(projects.findById(2L)).thenReturn(Optional.of(project));
        when(employeeMapper.toResponse(employee)).thenReturn(employeeResponse);
        assertThat(service.assignEmployee(1L, 2L)).isEqualTo(employeeResponse);
        assertThat(employee.getProjects()).contains(project);
    }

    @Test void removeEmployee_removesProjectFromEmployee() {
        Employee employee = new Employee(); employee.getProjects().add(project);
        when(employees.findById(1L)).thenReturn(Optional.of(employee));
        when(projects.findById(2L)).thenReturn(Optional.of(project));
        when(employeeMapper.toResponse(employee)).thenReturn(null);
        service.removeEmployee(1L, 2L);
        assertThat(employee.getProjects()).doesNotContain(project);
    }

    @Test void assignEmployee_throwsWhenEmployeeMissing() {
        when(employees.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.assignEmployee(1L, 2L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
