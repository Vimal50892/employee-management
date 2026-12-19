package com.vvdn.ems;

import com.vvdn.ems.client.NotificationClient;
import com.vvdn.ems.dto.EmployeeRequest;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.exception.DuplicateResourceException;
import com.vvdn.ems.exception.ResourceNotFoundException;
import com.vvdn.ems.mapper.EmployeeMapper;
import com.vvdn.ems.model.Department;
import com.vvdn.ems.model.Employee;
import com.vvdn.ems.model.Projects;
import com.vvdn.ems.repository.DepartmentRepository;
import com.vvdn.ems.repository.EmployeeRepository;
import com.vvdn.ems.security.JwtService;
import com.vvdn.ems.service.EmployeeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {
    @Mock EmployeeRepository employeeRepository;
    @Mock DepartmentRepository departmentRepository;
    @Mock EmployeeMapper employeeMapper;
    @Mock NotificationClient notificationClient;
    @InjectMocks EmployeeService service;
    @MockitoBean
    JwtService jwtService;
    @MockitoBean
    UserDetailsService userDetailsService;

    private Employee employee;
    private Department department;
    private EmployeeResponse response;
    private EmployeeRequest request;

    @BeforeEach
    void setUp() {
        employee = new Employee("Vimal", "vimal@example.com", 70000D);
        org.springframework.test.util.ReflectionTestUtils.setField(employee, "version", 0L);
        employee.setId(1L);
        department = new Department("Cloud");
        department.setId(2L);
        employee.setDepartment(department);
        response = new EmployeeResponse(1L, "Vimal", 2L, "Cloud", "vimal@example.com", List.of(), 70000D, java.util.List.of(), 0L, null, null, null, null);
        request = new EmployeeRequest("Vimal", "vimal@example.com", 2L, 70000D, null, 0L);
    }

    @Test @WithMockUser void getEmployees_withoutFilters_returnsPage() {
        var pageable = PageRequest.of(0, 10);
        when(employeeRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(employee)));
        when(employeeMapper.toResponse(employee)).thenReturn(response);
        var result = service.getEmployees(null, null, pageable);
        assertThat(result.content()).containsExactly(response);
        verify(employeeRepository).findAll(pageable);
    }

    @Test @WithMockUser void getEmployees_withBothFilters_returnsPage() {
        var pageable = PageRequest.of(0, 10);
        when(employeeRepository.findByNameContainingIgnoreCaseAndDepartmentId("vim", 2L, pageable)).thenReturn(new PageImpl<>(List.of(employee)));
        when(employeeMapper.toResponse(employee)).thenReturn(response);
        assertThat(service.getEmployees("vim", 2L, pageable).content()).containsExactly(response);
    }

    @Test @WithMockUser void getEmployees_withNameFilter_returnsPage() {
        var pageable = PageRequest.of(0, 10);
        when(employeeRepository.findByNameContainingIgnoreCase("vim", pageable)).thenReturn(new PageImpl<>(List.of(employee)));
        when(employeeMapper.toResponse(employee)).thenReturn(response);
        assertThat(service.getEmployees("vim", null, pageable).content()).containsExactly(response);
    }

    @Test @WithMockUser void getEmployees_withDepartmentFilter_returnsPage() {
        var pageable = PageRequest.of(0, 10);
        when(employeeRepository.findByDepartmentId(2L, pageable)).thenReturn(new PageImpl<>(List.of(employee)));
        when(employeeMapper.toResponse(employee)).thenReturn(response);
        assertThat(service.getEmployees(null, 2L, pageable).content()).containsExactly(response);
    }

    @Test @WithMockUser void findById_returnsEmployee_whenFound() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(employeeMapper.toResponse(employee)).thenReturn(response);
        assertThat(service.findById(1L)).isEqualTo(response);
    }

    @Test @WithMockUser void findById_throws_whenMissing() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("99");
    }

    @Test @WithMockUser void findBySalary_returnsEmployees() {
        when(employeeRepository.findBySalary(70000D)).thenReturn(List.of(employee));
        when(employeeMapper.toResponses(List.of(employee))).thenReturn(List.of(response));
        assertThat(service.findBySalary(70000D)).containsExactly(response);
    }

    @Test @WithMockUser void findBySalary_returnsEmptyListWhenNoEmployees() {
        when(employeeRepository.findBySalary(70000D)).thenReturn(List.of());
        when(employeeMapper.toResponses(List.of())).thenReturn(List.of());
        assertThat(service.findBySalary(70000D)).isEmpty();
    }

    @Test @WithMockUser void findBySalaryLessThan_returnsEmployees() {
        when(employeeRepository.findBySalaryLessThan(80000D)).thenReturn(List.of(employee));
        when(employeeMapper.toResponses(List.of(employee))).thenReturn(List.of(response));
        assertThat(service.findBySalaryLessThan(80000D)).containsExactly(response);
    }

    @Test @WithMockUser void findBySalaryLessThan_returnsEmptyListWhenNoEmployees() {
        when(employeeRepository.findBySalaryLessThan(80000D)).thenReturn(List.of());
        when(employeeMapper.toResponses(List.of())).thenReturn(List.of());
        assertThat(service.findBySalaryLessThan(80000D)).isEmpty();
    }

    @Test @WithMockUser void findBySalaryMoreThan_returnsEmployees() {
        when(employeeRepository.findBySalaryGreaterThan(60000D)).thenReturn(List.of(employee));
        when(employeeMapper.toResponses(List.of(employee))).thenReturn(List.of(response));
        assertThat(service.findBySalaryMoreThan(60000D)).containsExactly(response);
    }

    @Test @WithMockUser void findBySalaryMoreThan_returnsEmptyListWhenNoEmployees() {
        when(employeeRepository.findBySalaryGreaterThan(60000D)).thenReturn(List.of());
        when(employeeMapper.toResponses(List.of())).thenReturn(List.of());
        assertThat(service.findBySalaryMoreThan(60000D)).isEmpty();
    }

    @Test @WithMockUser void findBySalaryBetween_returnsEmployees() {
        when(employeeRepository.findBySalaryBetween(60000D, 80000D)).thenReturn(List.of(employee));
        when(employeeMapper.toResponses(List.of(employee))).thenReturn(List.of(response));
        assertThat(service.findBySalaryBetween(60000D, 80000D)).containsExactly(response);
    }

    @Test @WithMockUser void findBySalaryBetween_returnsEmptyListWhenNoEmployees() {
        when(employeeRepository.findBySalaryBetween(60000D, 80000D)).thenReturn(List.of());
        when(employeeMapper.toResponses(List.of())).thenReturn(List.of());
        assertThat(service.findBySalaryBetween(60000D, 80000D)).isEmpty();
    }

    @Test @WithMockUser void saveEmployee_savesWhenDepartmentExistsAndEmailIsUnique() {
        Employee mapped = new Employee(); mapped.setEmail(request.email());
        when(employeeMapper.toEntity(request)).thenReturn(mapped);
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(department));
        when(employeeRepository.existsByEmail(request.email())).thenReturn(false);
        when(employeeRepository.save(mapped)).thenReturn(employee);
        when(employeeMapper.toResponse(employee)).thenReturn(response);
        assertThat(service.saveEmployee(request)).isEqualTo(response);
        verify(notificationClient).sendWelcome(1L, "Vimal", "vimal@example.com");
        assertThat(mapped.getDepartment()).isEqualTo(department);
    }

    @Test @WithMockUser void saveEmployee_throwsWhenDepartmentMissing() {
        when(employeeMapper.toEntity(request)).thenReturn(new Employee());
        when(departmentRepository.findById(2L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.saveEmployee(request)).isInstanceOf(ResourceNotFoundException.class);
        verify(employeeRepository, never()).save(any());
    }

    @Test @WithMockUser void saveEmployee_throwsWhenEmailExists() {
        Employee mapped = new Employee(); mapped.setEmail(request.email());
        when(employeeMapper.toEntity(request)).thenReturn(mapped);
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(department));
        when(employeeRepository.existsByEmail(request.email())).thenReturn(true);
        assertThatThrownBy(() -> service.saveEmployee(request)).isInstanceOf(DuplicateResourceException.class);
        verify(employeeRepository, never()).save(any());
    }

    @Test @WithMockUser void updateEmployee_preservesAssignmentsWhenProjectIdsOmitted() {
        Projects project = new Projects();
        employee.getProjects().add(project);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(department));
        when(employeeRepository.existsByEmailAndIdNot(request.email(), 1L)).thenReturn(false);
        when(employeeRepository.saveAndFlush(employee)).thenReturn(employee);
        when(employeeMapper.toResponse(employee)).thenReturn(response);
        assertThat(service.updateEmployee(1L, request)).isEqualTo(response);
        verify(employeeMapper).updateEntity(request, employee);
        assertThat(employee.getProjects()).containsExactly(project);
    }

    @Test @WithMockUser void updateEmployee_throwsWhenEmployeeMissing() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.updateEmployee(1L, request)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test @WithMockUser void updateEmployee_throwsWhenDepartmentMissing() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(2L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.updateEmployee(1L, request)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test @WithMockUser void updateEmployee_throwsWhenEmailBelongsToAnotherEmployee() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(department));
        when(employeeRepository.existsByEmailAndIdNot(request.email(), 1L)).thenReturn(true);
        assertThatThrownBy(() -> service.updateEmployee(1L, request)).isInstanceOf(DuplicateResourceException.class);
        verify(employeeRepository, never()).save(any());
    }

    @Test @WithMockUser(roles="ADMIN") void deleteEmployee_deletesWhenFound() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        service.deleteEmployee(1L);
        verify(employeeRepository).deleteById(1L);
    }

    @Test @WithMockUser(roles="ADMIN") void deleteEmployee_throwsWhenMissing() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.deleteEmployee(1L)).isInstanceOf(ResourceNotFoundException.class);
        verify(employeeRepository, never()).deleteById(any());
    }
}
