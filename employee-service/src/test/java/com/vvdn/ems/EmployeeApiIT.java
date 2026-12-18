package com.vvdn.ems;


import com.jayway.jsonpath.JsonPath;
import com.vvdn.ems.model.Department;
import com.vvdn.ems.repository.DepartmentRepository;
import com.vvdn.ems.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public class EmployeeApiIT {
    @Autowired
    MockMvc mockMvc;
    @Autowired
    EmployeeRepository employeeRepository;
    @Autowired
    DepartmentRepository departmentRepository;

    Long departmentId;

    @BeforeEach
    void setUp(){
        employeeRepository.deleteAll();
        departmentRepository.deleteAll();

        Department dept=new Department();
        dept.setName("Engineering");
        departmentId=departmentRepository.save(dept).getId();
    }

    @Test
    @WithMockUser(roles="USER")
    void createThenReadEmployee() throws Exception{
        Long id = createEmployee("asha12@example.com");
        mockMvc.perform(get("/api/employees/{id}",id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("asha12@example.com"));
    }

    @Test
    @WithMockUser(roles="ADMIN")
    void blankNameIsRejected() throws Exception{
        String body= """
                {"name":"","email":"blank@example.com","salary":50000,"departmentId":%d}""".formatted(departmentId);
        mockMvc.perform(post("/api/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles="ADMIN")
    void missingEmployeeReturns404() throws Exception{
        mockMvc.perform(get("/api/employees/55"))
                .andExpect(status().isNotFound());
    }

    @Test
    void noLoginReturns401() throws Exception{
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateThenReadEmployee() throws Exception {
        Long id = createEmployee("asha@example.com");
        String update = """
                {"version":0,"name":"Asha Kumar","email":"kumar@example.com","salary":90000,"departmentId":%d}
                """.formatted(departmentId);

        mockMvc.perform(put("/api/employees/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(update))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/employees/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Asha Kumar"))
                .andExpect(jsonPath("$.email").value("kumar@example.com"))
                .andExpect(jsonPath("$.salary").value(90000.0));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deletedEmployeeReturns404() throws Exception {
        Long id = createEmployee("asha@example.com");

        mockMvc.perform(delete("/api/employees/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/employees/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "USER")
    void duplicateEmailReturns409() throws Exception {
        createEmployee("asha@example.com");

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeBody("asha@example.com")))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "USER")
    void fifteenEmployeesAreSplitAcrossTwoPages() throws Exception {
        for (int i = 0; i < 15; i++) {
            createEmployee("employee" + i + "@example.com");
        }

        mockMvc.perform(get("/api/employees").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(15))
                .andExpect(jsonPath("$.content.length()").value(10));

        mockMvc.perform(get("/api/employees").param("page", "1").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(15))
                .andExpect(jsonPath("$.content.length()").value(5));
    }

    @Test
    @WithMockUser(roles = "USER")
    void userCannotDeleteEmployee() throws Exception {
        Long id = createEmployee("asha@example.com");

        mockMvc.perform(delete("/api/employees/{id}", id))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/employees/{id}", id))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "asha", roles = "ADMIN")
    void staleVersionReturns409() throws Exception {
        Long id = createEmployee("asha@example.com");
        String url = "/api/employees/" + id;
        String original = mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.createdBy").value("asha"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String createdAt = JsonPath.read(original, "$.createdAt");
        String update = """
                {"name":"Updated","email":"asha@example.com","salary":95000,"departmentId":%d,"version":0}
                """.formatted(departmentId);

        mockMvc.perform(put(url).with(user("ravi").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.createdAt").value(createdAt))
                .andExpect(jsonPath("$.createdBy").value("asha"))
                .andExpect(jsonPath("$.updatedBy").value("ravi"))
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());

        mockMvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
                        .content(update.replace("Updated", "Stale")))
                .andExpect(status().isConflict());
        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated"))
                .andExpect(jsonPath("$.updatedBy").value("ravi"))
                .andExpect(jsonPath("$.version").value(1));
    }

    private Long createEmployee(String email) throws Exception {
        String response = mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeBody(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.departmentId").isNumber())
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.parse(response).read("$.id", Long.class);
    }

    private String employeeBody(String email) {
        return """
                {"name":"Asha Rao","email":"%s","salary":80000,"departmentId":%d}
                """.formatted(email, departmentId);
    }
}
