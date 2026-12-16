package com.vvdn.ems;

import com.vvdn.ems.config.SecurityConfig;
import com.vvdn.ems.controller.AuthController;
import com.vvdn.ems.model.AppUser;
import com.vvdn.ems.repository.AppUserRepository;
import com.vvdn.ems.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
@WithMockUser
class AuthControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean AuthenticationManager authManager;
    @MockitoBean AppUserRepository users;
    @MockitoBean PasswordEncoder encoder;
    @MockitoBean JwtService jwtService;
    @MockitoBean(name = "inMemoryUserDetailsManager") UserDetailsService userDetailsService;

    @Test void register_createsUserWithEncodedPasswordAndUserRole() throws Exception {
        when(users.findByUsername("asha")).thenReturn(Optional.empty());
        when(encoder.encode("secret")).thenReturn("encoded-secret");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"asha\",\"password\":\"secret\"}"))
                .andExpect(status().isCreated());
        verify(users).save(argThat(user -> user.getUsername().equals("asha")
                && user.getPassword().equals("encoded-secret") && user.getRole().equals("USER")));
    }

    @Test void register_returnsConflictForExistingUsername() throws Exception {
        when(users.findByUsername("asha")).thenReturn(Optional.of(new AppUser()));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"asha\",\"password\":\"secret\"}"))
                .andExpect(status().isConflict());
        verify(users, never()).save(any());
    }

    @Test void register_rejectsBlankCredentials() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\" \",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test void login_authenticatesAndReturnsToken() throws Exception {
        AppUser user = new AppUser(); user.setUsername("asha"); user.setPassword("encoded"); user.setRole("USER");
        when(users.findByUsername("asha")).thenReturn(Optional.of(user));
        when(jwtService.generate("asha", "USER")).thenReturn("signed-token");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"asha\",\"password\":\"secret\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").value("signed-token"))
                .andExpect(jsonPath("$.username").value("asha")).andExpect(jsonPath("$.role").value("USER"));
        verify(authManager).authenticate(new UsernamePasswordAuthenticationToken("asha", "secret"));
    }

    @Test void login_rejectsBlankCredentials() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());
    }
}
