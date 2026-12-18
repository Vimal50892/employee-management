package com.vvdn.ems;

import com.jayway.jsonpath.JsonPath;
import com.vvdn.ems.model.Department;
import com.vvdn.ems.repository.DepartmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
		"spring.profiles.active=test",
		"spring.datasource.url=jdbc:h2:mem:version_test;DB_CLOSE_DELAY=-1",
        "spring.cache.type=none",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.flyway.enabled=false",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"app.jwt-secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.jwt-expiration-ms=3600000"
})
@AutoConfigureMockMvc
@WithMockUser(username = "asha", roles = "ADMIN")
class VersionedApiTest {
    @Autowired MockMvc mvc;
    @Autowired DepartmentRepository departments;

    @ParameterizedTest
    @ValueSource(strings = {"employees", "departments", "projects"})
    void updateRequiresCurrentVersion(String resource) throws Exception {
        String path = "/api/" + resource;
        String fields = "";
        if (resource.equals("employees")) {
            Long id = departments.save(new Department("Cloud")).getId();
            fields = ",\"email\":\"asha@example.com\",\"salary\":50000,\"departmentId\":" + id;
        }
        String created = mvc.perform(post(path).contentType("application/json")
                        .content("{\"name\":\"Original\"" + fields + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(0))
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(created, "$.id");
        String url = path + "/" + id;
        String body = "{\"name\":\"Updated\"" + fields;
        for (String suffix : new String[]{"}", ",\"version\":null}", ",\"version\":-1}"}) {
            mvc.perform(put(url).contentType("application/json").content(body + suffix))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.version").exists());
        }
        String update = body + ",\"version\":0}";
        mvc.perform(put(url).contentType("application/json").content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));
        mvc.perform(put(url).contentType("application/json").content(update.replace("Updated", "Stale")))
                .andExpect(status().isConflict());
        mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated"))
                .andExpect(jsonPath("$.version").value(1));
    }

    @Test
    void auditingPreservesCreationAndHibernateRejectsDetachedStaleWrite() {
        Department original = departments.saveAndFlush(new Department("Operations"));
        assertThat(original.getCreatedBy()).isEqualTo("asha");
        assertThat(original.getCreatedAt()).isNotNull();
        Department other = departments.findById(original.getId()).orElseThrow();
        other.setName("Support");
        Department saved = departments.saveAndFlush(other);
        assertThat(saved.getCreatedAt()).isEqualTo(other.getCreatedAt());
        assertThat(saved.getUpdatedAt()).isAfterOrEqualTo(saved.getCreatedAt());
        assertThat(saved.getUpdatedBy()).isEqualTo("asha");
        original.setName("Stale");
        assertThatThrownBy(() -> departments.saveAndFlush(original))
                .isInstanceOf(OptimisticLockingFailureException.class);
    }
}
