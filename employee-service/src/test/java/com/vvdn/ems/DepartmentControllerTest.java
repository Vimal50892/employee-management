package com.vvdn.ems;

import com.vvdn.ems.config.SecurityConfig;
import com.vvdn.ems.controller.DepartmentController;
import com.vvdn.ems.dto.DepartmentRequest;
import com.vvdn.ems.dto.DepartmentResponse;
import com.vvdn.ems.exception.DuplicateResourceException;
import com.vvdn.ems.exception.InvalidOperationException;
import com.vvdn.ems.exception.ResourceNotFoundException;
import com.vvdn.ems.service.DepartmentService;
import com.vvdn.ems.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DepartmentController.class)
@Import(SecurityConfig.class)
@WithMockUser
class DepartmentControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean DepartmentService service;
    @MockitoBean JwtService jwtService;
    @MockitoBean(name="inMemoryUserDetailsManager") UserDetailsService userDetailsService;
    private DepartmentResponse department() { return new DepartmentResponse(1L, "Engineering", 0L); }

    @Test void getAll_returnsDepartments() throws Exception {
        when(service.getAll()).thenReturn(List.of(department()));
        mvc.perform(get("/api/departments")).andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Engineering"));
    }
    @Test void getById_returns404WhenMissing() throws Exception {
        when(service.getDepartmentById(99L)).thenThrow(new ResourceNotFoundException("missing"));
        mvc.perform(get("/api/departments/99")).andExpect(status().isNotFound());
    }
    @Test void getByName_returnsDepartment() throws Exception {
        when(service.getDepartmentByName("Engineering")).thenReturn(department());
        mvc.perform(get("/api/departments/name/Engineering")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
    }
    @Test void getEmployees_returnsList() throws Exception {
        when(service.getEmployeesByDepartment(1L)).thenReturn(List.of());
        mvc.perform(get("/api/departments/1/employees")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }
    @Test @WithMockUser(roles = "ADMIN") void create_returns201() throws Exception {
        when(service.addDepartment(any(DepartmentRequest.class))).thenReturn(department());
        mvc.perform(post("/api/departments").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Engineering\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Engineering"));
    }
    @Test @WithMockUser(roles = "ADMIN") void create_rejectsBlankName() throws Exception {
        mvc.perform(post("/api/departments").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());
    }
    @Test @WithMockUser(roles = "ADMIN") void create_returnsConflictForDuplicateName() throws Exception {
        when(service.addDepartment(any(DepartmentRequest.class))).thenThrow(new DuplicateResourceException("duplicate"));
        mvc.perform(post("/api/departments").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Engineering\"}"))
                .andExpect(status().isConflict());
    }
    @Test @WithMockUser(roles = "ADMIN") void update_returnsUpdatedDepartment() throws Exception {
        when(service.updateDepartment(eq(1L), any(DepartmentRequest.class))).thenReturn(department());
        mvc.perform(put("/api/departments/1").contentType(MediaType.APPLICATION_JSON).content("{\"version\":0,\"name\":\"Engineering\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
    }
    @Test @WithMockUser(roles = "ADMIN") void delete_returns204() throws Exception {
        mvc.perform(delete("/api/departments/1")).andExpect(status().isNoContent());
        verify(service).deleteDepartment(1L);
    }
    @Test @WithMockUser(roles = "ADMIN") void delete_returns400WhenInUse() throws Exception {
        doThrow(new InvalidOperationException("in use")).when(service).deleteDepartment(1L);
        mvc.perform(delete("/api/departments/1")).andExpect(status().isBadRequest());
    }
}
