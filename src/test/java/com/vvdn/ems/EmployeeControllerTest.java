package com.vvdn.ems;

import com.vvdn.ems.config.SecurityConfig;
import com.vvdn.ems.controller.EmployeeController;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.dto.PageResponse;
import com.vvdn.ems.exception.DuplicateResourceException;
import com.vvdn.ems.exception.ResourceNotFoundException;
import com.vvdn.ems.service.EmployeeService;
import com.vvdn.ems.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EmployeeController.class)
@Import(SecurityConfig.class)
@WithMockUser
class EmployeeControllerTest {
    @Autowired MockMvc mockMvc;
    @MockitoBean EmployeeService service;
    @MockitoBean JwtService jwtService;
    @MockitoBean(name="inMemoryUserDetailsManager") UserDetailsService userDetailsService;

    private EmployeeResponse employee() {
        return new EmployeeResponse(1L, "Vimal", 1L, "Cloud", "vimal@example.com", List.of(), 70000D, java.util.List.of(), 0L, null, null, null, null);
    }

    @Test void getById_returns200() throws Exception {
        when(service.findById(1L)).thenReturn(employee());
        mockMvc.perform(get("/api/employees/1")).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Vimal"));
    }

    @Test void getById_returns404WhenMissing() throws Exception {
        when(service.findById(99L)).thenThrow(new ResourceNotFoundException("No employee found for ID=99"));
        mockMvc.perform(get("/api/employees/99")).andExpect(status().isNotFound());
    }

    @Test void getAll_returns200() throws Exception {
        when(service.getEmployees(isNull(), isNull(), any())).thenReturn(new PageResponse<>(List.of(employee()), 0, 10, 1, 1, true));
        mockMvc.perform(get("/api/employees")).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].name").value("Vimal"));
    }

    @Test void getAll_passesFiltersToService() throws Exception {
        when(service.getEmployees(eq("vim"), eq(2L), any())).thenReturn(new PageResponse<>(List.of(), 0, 10, 0, 0, true));
        mockMvc.perform(get("/api/employees").param("name", "vim").param("departmentId", "2"))
                .andExpect(status().isOk());
        verify(service).getEmployees(eq("vim"), eq(2L), any());
    }

    @Test void getAll_withNameFilter_returnsPaginatedEmployeeMatches() throws Exception {
        when(service.getEmployees(eq("vim"), isNull(), any()))
                .thenReturn(new PageResponse<>(List.of(employee()), 0, 10, 1, 1, true));

        mockMvc.perform(get("/api/employees").param("name", "vim")
                        .param("page", "0").param("size", "10").param("sort", "name,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Vimal"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.last").value(true));

        verify(service).getEmployees(eq("vim"), isNull(), any());
    }

    @Test void getBySalaryRange_returns200() throws Exception {
        when(service.findBySalaryBetween(60000D, 80000D)).thenReturn(List.of(employee()));
        mockMvc.perform(get("/api/employees/salaryRange").param("minSalary", "60000").param("maxSalary", "80000"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(1));
    }

    @Test void getByMinSalary_returns200() throws Exception {
        when(service.findBySalaryMoreThan(60000D)).thenReturn(List.of(employee()));
        mockMvc.perform(get("/api/employees/salaryMin").param("minSalary", "60000")).andExpect(status().isOk());
    }

    @Test void getByMaxSalary_returns200() throws Exception {
        when(service.findBySalaryLessThan(80000D)).thenReturn(List.of(employee()));
        mockMvc.perform(get("/api/employees/salaryMax").param("maxSalary", "80000")).andExpect(status().isOk());
    }

    @Test void getBySalary_returns200() throws Exception {
        when(service.findBySalary(70000D)).thenReturn(List.of(employee()));
        mockMvc.perform(get("/api/employees/salary").param("salary", "70000")).andExpect(status().isOk());
    }

    @Test void salarySearch_returnsEmptyListWhenNoResults() throws Exception {
        when(service.findBySalaryBetween(60000D, 80000D)).thenReturn(List.of());
        mockMvc.perform(get("/api/employees/salaryRange").param("minSalary", "60000").param("maxSalary", "80000"))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test void create_returns201() throws Exception {
        when(service.saveEmployee(any())).thenReturn(employee());
        mockMvc.perform(post("/api/employees").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Vimal\",\"email\":\"vimal@example.com\",\"departmentId\":1,\"salary\":70000}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(1));
    }

    @Test void create_returns400WhenInvalid() throws Exception {
        mockMvc.perform(post("/api/employees").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\",\"email\":\"bad\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test void create_returns404WhenDepartmentMissing() throws Exception {
        when(service.saveEmployee(any())).thenThrow(new ResourceNotFoundException("Department not found with ID:1"));
        mockMvc.perform(post("/api/employees").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Vimal\",\"email\":\"vimal@example.com\",\"departmentId\":1,\"salary\":70000}"))
                .andExpect(status().isNotFound());
    }

    @Test void create_returnsConflictWhenEmailExists() throws Exception {
        when(service.saveEmployee(any())).thenThrow(new DuplicateResourceException("Employee with same Email already exist"));
        mockMvc.perform(post("/api/employees").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Vimal\",\"email\":\"vimal@example.com\",\"departmentId\":1,\"salary\":70000}"))
                .andExpect(status().isConflict());
    }

    @Test void update_returns200() throws Exception {
        when(service.updateEmployee(eq(1L), any())).thenReturn(employee());
        mockMvc.perform(put("/api/employees/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":0,\"name\":\"Vimal\",\"email\":\"vimal@example.com\",\"departmentId\":1,\"salary\":70000}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Vimal"));
    }

    @Test void update_returns400WhenInvalid() throws Exception {
        mockMvc.perform(put("/api/employees/1").contentType(MediaType.APPLICATION_JSON).content("{\"version\":0,\"name\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test void update_returns404WhenMissing() throws Exception {
        when(service.updateEmployee(eq(99L), any())).thenThrow(new ResourceNotFoundException("Employee not found with ID:99"));
        mockMvc.perform(put("/api/employees/99").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":0,\"name\":\"Vimal\",\"email\":\"vimal@example.com\",\"departmentId\":1,\"salary\":70000}"))
                .andExpect(status().isNotFound());
    }

    @Test @WithMockUser(roles = "ADMIN") void delete_returns204() throws Exception {
        doNothing().when(service).deleteEmployee(1L);
        mockMvc.perform(delete("/api/employees/1")).andExpect(status().isNoContent());
    }

    @Test @WithMockUser(roles = "ADMIN") void delete_returns404WhenMissing() throws Exception {
        doThrow(new ResourceNotFoundException("Employee not found with ID:99")).when(service).deleteEmployee(99L);
        mockMvc.perform(delete("/api/employees/99")).andExpect(status().isNotFound());
    }
}
