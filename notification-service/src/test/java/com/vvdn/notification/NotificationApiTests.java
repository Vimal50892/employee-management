package com.vvdn.notification;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class NotificationApiTests {

    @TestConfiguration(proxyBeanMethods = false)
    static class Database {
        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18.6");
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clearHistory() {
        jdbc.update("DELETE FROM notification");
    }

    @Test
    void welcomeIsPersistedWithGeneratedIdAndTimestamp() throws Exception {
        mvc.perform(post("/api/notifications/welcome")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"employeeId":42,"name":"Asha","email":"asha@example.com"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.employeeId").value(42))
                .andExpect(jsonPath("$.recipient").value("asha@example.com"))
                .andExpect(jsonPath("$.message").value("Welcome to the company, Asha!"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        mvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].message").value("Welcome to the company, Asha!"))
                .andExpect(jsonPath("$[0].employeeId").value(42));
    }

    @Test
    void historyReturnsOnlyTheLatestFiftyNewestFirst() throws Exception {
        seedHistory();
        mvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(50))
                .andExpect(jsonPath("$[0].message").value("Message 52"))
                .andExpect(jsonPath("$[49].message").value("Message 3"));
    }

    @Test
    void employeeHistoryExcludesOtherEmployeesAndHasNoFiftyRowLimit() throws Exception {
        seedHistory();
        mvc.perform(get("/api/notifications").param("employeeId", "42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(51))
                .andExpect(jsonPath("$[0].message").value("Message 51"))
                .andExpect(jsonPath("$[50].message").value("Message 1"));
    }

    @Test
    void unknownEmployeeHasEmptyHistory() throws Exception {
        seedHistory();
        mvc.perform(get("/api/notifications").param("employeeId", "99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void invalidEmployeeFilterReturnsBadRequest() throws Exception {
        mvc.perform(get("/api/notifications").param("employeeId", "invalid"))
                .andExpect(status().isBadRequest());
    }

    private void seedHistory() {
        jdbc.update("""
                INSERT INTO notification (employee_id, recipient, message)
                SELECT CASE WHEN n = 52 THEN 43 ELSE 42 END, 'test@example.com', 'Message ' || n
                FROM generate_series(1, 52) AS n ORDER BY n
                """);
    }
}
