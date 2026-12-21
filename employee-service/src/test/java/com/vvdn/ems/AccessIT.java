package com.vvdn.ems;

import com.vvdn.ems.dto.AuthResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AccessIT extends ApiFixture {
    static final String REGISTER = "/api/auth/register";
    static final String LOGIN = "/api/auth/login";
    static final String LOGIN_DATA = "{\"username\":\"lee\",\"password\":\"samplePass\"}";

    @Test
    void credentialsAndBearerLifetime(@Autowired ObjectMapper mapper, @Autowired PasswordEncoder encoder)
            throws Exception {
        http.perform(json(post(REGISTER), LOGIN_DATA)).andExpect(status().isCreated());
        var hash = sql.queryForObject("select password from app_users", String.class);
        assertThat(hash).isNotEqualTo("samplePass");
        assertThat(encoder.matches("samplePass", hash)).isTrue();
        http.perform(json(post(REGISTER), LOGIN_DATA)).andExpect(status().isConflict());
        http.perform(json(post(LOGIN), LOGIN_DATA.replace("samplePass", "wrong")))
                .andExpect(status().isUnauthorized());
        var login = http.perform(json(post(LOGIN), LOGIN_DATA)).andExpect(status().isOk()).andReturn();
        var session = mapper.readValue(login.getResponse().getContentAsByteArray(), AuthResponse.class);
        assertThat(session.username()).isEqualTo("lee");
        assertThat(session.role()).isEqualTo("USER");
        String bearer = "Bearer " + session.token();
        http.perform(get(EMP).header("Authorization", bearer)).andExpect(status().isOk());
        http.perform(delete(EMP + "/1").header("Authorization", bearer)).andExpect(status().isForbidden());
        sql.update("delete from app_users");
        http.perform(get(EMP).header("Authorization", bearer)).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {REGISTER, LOGIN})
    void emptyCredentials(String path) throws Exception {
        for (String field : new String[]{"lee", "samplePass"}) {
            http.perform(json(post(path), LOGIN_DATA.replace(field, " "))).andExpect(status().isBadRequest());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {EMP, DEP, PRJ})
    void anonymousAndRegularUsers(String path) throws Exception {
        http.perform(get(path)).andExpect(status().isUnauthorized());
        http.perform(get(path).header("Authorization", "Bearer broken")).andExpect(status().isUnauthorized());
        http.perform(get(path).with(user("lee"))).andExpect(status().isOk());
        http.perform(delete(path + "/1").with(user("lee"))).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {DEP, PRJ})
    void catalogWritesRequireAdmin(String path) throws Exception {
        http.perform(post(path).with(user("lee"))).andExpect(status().isForbidden());
        http.perform(put(path + "/1").with(user("lee"))).andExpect(status().isForbidden());
    }

    @Test
    void anonymousCannotChangeMembership() throws Exception {
        String link = EMP + "/1/projects/1";
        http.perform(post(link)).andExpect(status().isUnauthorized());
        http.perform(delete(link)).andExpect(status().isUnauthorized());
    }
}
