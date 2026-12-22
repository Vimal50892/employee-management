package com.vvdn.ems;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.jwt-secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@AutoConfigureMockMvc
@Import(ApiFixture.Infrastructure.class)
abstract class ApiFixture {
    static final String EMP = "/api/employees";
    static final String DEP = "/api/departments";
    static final String PRJ = "/api/projects";

    @TestConfiguration(proxyBeanMethods = false)
    static class Infrastructure {
        @Bean @ServiceConnection
        PostgreSQLContainer database() {
            return new PostgreSQLContainer("postgres:18.6");
        }

        @Bean @ServiceConnection(name = "redis")
        GenericContainer<?> redis() {
            return new GenericContainer<>("redis:7").withExposedPorts(6379);
        }
    }

    @Autowired MockMvc http;
    @Autowired JdbcTemplate sql;
    @Autowired CacheManager caches;
    @MockitoBean RabbitTemplate rabbitTemplate;

    @BeforeEach
    void reset() {
        caches.getCacheNames().forEach(name -> caches.getCache(name).clear());
        sql.execute("truncate employee_projects, employee, departments, projects, app_users restart identity");
        sql.update("insert into departments(name) values ('Design'), ('QA')");
        sql.update("insert into projects(name) values ('Atlas'), ('Maps')");
    }

    ResultActions admin(MockHttpServletRequestBuilder request, int expected) throws Exception {
        return http.perform(request.with(user("manager").roles("ADMIN")))
                .andExpect(status().is(expected));
    }

    MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType("application/json").content(body);
    }

    void seedEmployees() {
        sql.update("""
            insert into employee(name,email,salary,department_id) values
            ('Anna','a@example.org',100,1), ('Joanna','j@example.org',200,2),
            ('Ben','b@example.org',300,1)
            """);
    }
}
