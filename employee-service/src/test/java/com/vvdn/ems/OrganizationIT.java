package com.vvdn.ems;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OrganizationIT extends ApiFixture {
    static final String NEW = "{\"name\":\"Research\"}";
    static final String UPDATE = "{\"name\":\"Labs\",\"version\":0}";

    @ParameterizedTest
    @ValueSource(strings = {DEP, PRJ})
    void lifecycleAndVersionConflicts(String path) throws Exception {
        String item = path + "/3";
        admin(get(path), 200).andExpect(jsonPath("$.length()").value(2));
        admin(json(post(path), NEW), 201).andExpect(jsonPath("$.id").value(3));
        admin(get(path), 200).andExpect(jsonPath("$.length()").value(3));
        admin(get(item), 200).andExpect(jsonPath("$.name").value("Research"));
        admin(json(put(item), NEW), 400);
        admin(json(put(item), UPDATE), 200).andExpect(jsonPath("$.version").value(1));
        admin(json(put(item), UPDATE), 409);
        admin(get(item), 200).andExpect(jsonPath("$.name").value("Labs"));
        admin(delete(item), 204);
        admin(get(item), 404);
        admin(json(put(item), UPDATE), 404);
        admin(delete(item), 404);
        admin(get(path), 200).andExpect(jsonPath("$.length()").value(2));
    }

    @ParameterizedTest
    @ValueSource(strings = {DEP, PRJ})
    void invalidNamesAndVersions(String path) throws Exception {
        admin(json(post(path), "{\"name\":\" \"}"), 400);
        admin(json(put(path + "/1"), UPDATE.replace("Labs", "")), 400);
        admin(json(put(path + "/1"), UPDATE.replace("0", "-1")), 400);
    }

    @Test
    void duplicateDepartmentAndCachedLookups() throws Exception {
        admin(json(post(DEP), NEW.replace("Research", "QA")), 409);
        admin(json(put(DEP + "/1"), UPDATE.replace("Labs", "QA")), 409);
        admin(get(DEP + "/name/Design"), 200).andExpect(jsonPath("$.id").value(1));
        admin(get(DEP + "/1"), 200);
        sql.update("update departments set name='Direct' where id=1");
        admin(get(DEP + "/1"), 200).andExpect(jsonPath("$.name").value("Design"));
        admin(get(DEP + "/name/Design"), 200);
        admin(json(put(DEP + "/1"), UPDATE), 200);
        admin(get(DEP + "/name/Design"), 404);
        admin(get(DEP + "/name/Labs"), 200);
        admin(get(DEP + "/1"), 200).andExpect(jsonPath("$.name").value("Labs"));
        admin(delete(DEP + "/1"), 204);
        admin(get(DEP + "/name/Labs"), 404);
        admin(get(DEP + "/1"), 404);
    }

    @ParameterizedTest
    @ValueSource(strings = {"USER", "ADMIN"})
    void membershipAndDeletionGuards(String role) throws Exception {
        seedEmployees();
        String link = EMP + "/1/projects/1";
        http.perform(post(link).with(user("sam").roles(role))).andExpect(status().isOk())
                .andExpect(jsonPath("$.projectNames[0]").value("Atlas"));
        admin(get(DEP + "/1/employees"), 200).andExpect(jsonPath("$.length()").value(2));
        admin(delete(DEP + "/1"), 400);
        admin(delete(PRJ + "/1"), 400);
        http.perform(delete(link).with(user("sam").roles(role))).andExpect(status().isOk())
                .andExpect(jsonPath("$.projectIds").isEmpty());
        admin(delete(PRJ + "/1"), 204);
        admin(post(link), 404);
        admin(delete(link), 404);
        admin(post(EMP + "/99/projects/2"), 404);
        admin(delete(EMP + "/99/projects/2"), 404);
    }
}
