package com.vvdn.ems;

import com.vvdn.ems.config.SecurityConfig;
import com.vvdn.ems.controller.EmployeeController;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.security.JwtAuthFilter;
import com.vvdn.ems.security.JwtService;
import com.vvdn.ems.service.EmployeeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmployeeController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, SecurityAuthorizationTest.WebSecurityTestConfiguration.class})
class SecurityAuthorizationTest {
    @Autowired MockMvc mvc;
    @MockitoBean EmployeeService employeeService;
    @MockitoBean JwtService jwtService;
    @MockitoBean(name="appUserDetailsService") UserDetailsService userDetailsService;

    @TestConfiguration(proxyBeanMethods = false)
    @EnableWebSecurity
    static class WebSecurityTestConfiguration {}

    @Test void protectedEndpoint_rejectsAnonymousUser() throws Exception {
        mvc.perform(get("/api/employees/1")).andExpect(status().isUnauthorized());
        verifyNoInteractions(employeeService);
    }

    @Test void bearerToken_authenticatesRequest() throws Exception {
        when(jwtService.extractUsername("valid-token")).thenReturn("vimal");
        when(userDetailsService.loadUserByUsername("vimal"))
                .thenReturn(User.withUsername("vimal").password("encoded").roles("USER").build());
        when(employeeService.findById(1L)).thenReturn(
                new EmployeeResponse(1L, "Vimal", 1L, "Cloud", "vimal@example.com", java.util.List.of(), 70000D));

        mvc.perform(get("/api/employees/1").header("Authorization", "Bearer valid-token"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Vimal"));
        verify(userDetailsService).loadUserByUsername("vimal");
    }

    @Test void invalidBearerToken_isRejected() throws Exception {
        when(jwtService.extractUsername("invalid-token"))
                .thenThrow(new io.jsonwebtoken.MalformedJwtException("malformed"));

        mvc.perform(get("/api/employees/1").header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(employeeService);
    }

    @Test void delete_forbidsNonAdmin() throws Exception {
        mvc.perform(delete("/api/employees/1").with(user("ordinary").roles("USER"))).andExpect(status().isForbidden());
        verifyNoInteractions(employeeService);
    }

    @Test void delete_allowsAdmin() throws Exception {
        mvc.perform(delete("/api/employees/1").with(user("admin").roles("ADMIN"))).andExpect(status().isNoContent());
        verify(employeeService).deleteEmployee(1L);
    }

}
