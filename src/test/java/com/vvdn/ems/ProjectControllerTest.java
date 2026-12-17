package com.vvdn.ems;

import com.vvdn.ems.config.SecurityConfig;
import com.vvdn.ems.controller.ProjectController;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.dto.ProjectRequest;
import com.vvdn.ems.dto.ProjectResponse;
import com.vvdn.ems.exception.InvalidOperationException;
import com.vvdn.ems.exception.ResourceNotFoundException;
import com.vvdn.ems.service.ProjectService;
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

@WebMvcTest(ProjectController.class)
@Import(SecurityConfig.class)
@WithMockUser
class ProjectControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean ProjectService service;
    @MockitoBean JwtService jwtService;
    @MockitoBean(name="inMemoryUserDetailsManager") UserDetailsService userDetailsService;
    private ProjectResponse project() { return new ProjectResponse(2L, "Migration", 0L); }
    private EmployeeResponse employee() { return new EmployeeResponse(1L, "Asha", 1L, "Eng", "asha@example.com", List.of("Migration"), 1D, java.util.List.of(), 0L, null, null, null, null); }

    @Test void getAll_returnsProjects() throws Exception {
        when(service.findAll()).thenReturn(List.of(project()));
        mvc.perform(get("/api/projects")).andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Migration"));
    }
    @Test void getById_returns404WhenMissing() throws Exception {
        when(service.findById(99L)).thenThrow(new ResourceNotFoundException("missing"));
        mvc.perform(get("/api/projects/99")).andExpect(status().isNotFound());
    }
    @Test @WithMockUser(roles = "ADMIN") void create_returns201() throws Exception {
        when(service.create(any(ProjectRequest.class))).thenReturn(project());
        mvc.perform(post("/api/projects").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Migration\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(2));
    }
    @Test @WithMockUser(roles = "ADMIN") void create_rejectsBlankName() throws Exception {
        mvc.perform(post("/api/projects").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest());
    }
    @Test @WithMockUser(roles = "ADMIN") void update_returnsProject() throws Exception {
        when(service.update(eq(2L), any(ProjectRequest.class))).thenReturn(project());
        mvc.perform(put("/api/projects/2").contentType(MediaType.APPLICATION_JSON).content("{\"version\":0,\"name\":\"Migration\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Migration"));
    }
    @Test @WithMockUser(roles = "ADMIN") void delete_returns204() throws Exception {
        mvc.perform(delete("/api/projects/2")).andExpect(status().isNoContent());
        verify(service).delete(2L);
    }
    @Test @WithMockUser(roles = "ADMIN") void delete_returns400WhenInUse() throws Exception {
        doThrow(new InvalidOperationException("in use")).when(service).delete(2L);
        mvc.perform(delete("/api/projects/2")).andExpect(status().isBadRequest());
    }
    @Test void assignEmployee_returnsUpdatedEmployee() throws Exception {
        when(service.assignEmployee(1L, 2L)).thenReturn(employee());
        mvc.perform(post("/api/employees/1/projects/2")).andExpect(status().isOk()).andExpect(jsonPath("$.projectNames[0]").value("Migration"));
    }
    @Test @WithMockUser(roles = "ADMIN") void removeEmployee_returnsUpdatedEmployee() throws Exception {
        when(service.removeEmployee(1L, 2L)).thenReturn(employee());
        mvc.perform(delete("/api/employees/1/projects/2")).andExpect(status().isOk());
    }

}
