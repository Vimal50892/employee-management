package com.vvdn.ems;

import com.vvdn.ems.dto.DepartmentRequest;
import com.vvdn.ems.dto.DepartmentResponse;
import com.vvdn.ems.exception.DuplicateResourceException;
import com.vvdn.ems.exception.InvalidOperationException;
import com.vvdn.ems.exception.ResourceNotFoundException;
import com.vvdn.ems.mapper.DepartmentMapper;
import com.vvdn.ems.mapper.EmployeeMapper;
import com.vvdn.ems.model.Department;
import com.vvdn.ems.repository.DepartmentRepository;
import com.vvdn.ems.repository.EmployeeRepository;
import com.vvdn.ems.service.DepartmentService;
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
class DepartmentServiceTest {
    @Mock DepartmentRepository departments;
    @Mock DepartmentMapper departmentMapper;
    @Mock EmployeeMapper employeeMapper;
    @Mock EmployeeRepository employees;
    @InjectMocks DepartmentService service;
    Department department;
    DepartmentRequest request;
    DepartmentResponse response;

    @BeforeEach void setUp() {
        department = new Department(); org.springframework.test.util.ReflectionTestUtils.setField(department, "version", 0L);
        department.setId(1L); department.setName("Engineering");
        request = new DepartmentRequest("Engineering", 0L); response = new DepartmentResponse(1L, "Engineering", 0L);
    }

    @Test void getAll_mapsDepartments() {
        when(departments.findAll()).thenReturn(List.of(department));
        when(departmentMapper.toResponses(List.of(department))).thenReturn(List.of(response));
        assertThat(service.getAll()).containsExactly(response);
    }

    @Test void getDepartmentById_returnsDepartment() {
        when(departments.findDepartmentById(1L)).thenReturn(Optional.of(department));
        when(departmentMapper.entityToResponse(department)).thenReturn(response);
        assertThat(service.getDepartmentById(1L)).isEqualTo(response);
    }

    @Test void getDepartmentById_throwsWhenMissing() {
        when(departments.findDepartmentById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getDepartmentById(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test void getDepartmentByName_returnsDepartment() {
        when(departments.findDepartmentByName("Engineering")).thenReturn(Optional.of(department));
        when(departmentMapper.entityToResponse(department)).thenReturn(response);
        assertThat(service.getDepartmentByName("Engineering")).isEqualTo(response);
    }

    @Test void getEmployeesByDepartment_mapsEmployees() {
        when(departments.findEmployeesByDepartment(1L)).thenReturn(List.of());
        when(employeeMapper.toResponses(List.of())).thenReturn(List.of());
        assertThat(service.getEmployeesByDepartment(1L)).isEmpty();
    }

    @Test void addDepartment_savesWhenNameIsUnique() {
        when(departments.existsByName("Engineering")).thenReturn(false);
        when(departmentMapper.requestToEntity(request)).thenReturn(department);
        when(departments.save(department)).thenReturn(department);
        when(departmentMapper.entityToResponse(department)).thenReturn(response);
        assertThat(service.addDepartment(request)).isEqualTo(response);
    }

    @Test void addDepartment_throwsWhenNameExists() {
        when(departments.existsByName("Engineering")).thenReturn(true);
        assertThatThrownBy(() -> service.addDepartment(request)).isInstanceOf(DuplicateResourceException.class);
        verify(departments, never()).save(any());
    }

    @Test void updateDepartment_updatesExistingDepartment() {
        when(departments.findDepartmentById(1L)).thenReturn(Optional.of(department));
        when(departments.existsDepartmentByNameAndIdNot("Engineering", 1L)).thenReturn(false);
        when(departments.saveAndFlush(department)).thenReturn(department);
        when(departmentMapper.entityToResponse(department)).thenReturn(response);
        assertThat(service.updateDepartment(1L, request)).isEqualTo(response);
        verify(departmentMapper).updateEntity(request, department);
    }

    @Test void updateDepartment_throwsWhenNameBelongsToAnotherDepartment() {
        when(departments.findDepartmentById(1L)).thenReturn(Optional.of(department));
        when(departments.existsDepartmentByNameAndIdNot("Engineering", 1L)).thenReturn(true);
        assertThatThrownBy(() -> service.updateDepartment(1L, request)).isInstanceOf(DuplicateResourceException.class);
    }

    @Test void deleteDepartment_deletesWhenUnused() {
        when(departments.findById(1L)).thenReturn(Optional.of(department));
        when(employees.existsEmployeeByDepartment(department)).thenReturn(false);
        service.deleteDepartment(1L);
        verify(departments).delete(department);
    }

    @Test void deleteDepartment_rejectsDepartmentWithEmployees() {
        when(departments.findById(1L)).thenReturn(Optional.of(department));
        when(employees.existsEmployeeByDepartment(department)).thenReturn(true);
        assertThatThrownBy(() -> service.deleteDepartment(1L)).isInstanceOf(InvalidOperationException.class);
        verify(departments, never()).delete(any());
    }
}
