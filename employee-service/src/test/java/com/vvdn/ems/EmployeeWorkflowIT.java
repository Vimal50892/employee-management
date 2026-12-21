package com.vvdn.ems;

import com.vvdn.ems.config.RabbitConfig;
import com.vvdn.ems.event.EmployeeCreatedEvent;
import org.mockito.ArgumentCaptor;
import com.vvdn.ems.repository.EmployeeRepository;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EmployeeWorkflowIT extends ApiFixture {
    @Autowired ObjectMapper mapper;

    ObjectNode person() {
        return mapper.createObjectNode().put("name", "Kay").put("email", "k@example.org")
                .put("departmentId", 1).put("salary", 500);
    }

    String withProjects(int version, int... ids) {
        var body = person().put("version", version);
        var projects = body.putArray("projectIds");
        for (int id : ids) projects.add(id);
        return body.toString();
    }

    @Test
    void createUpdateAndDeletePreserveAuditAndNotifyOnce() throws Exception {
        admin(json(post(EMP), withProjects(0, 1, 1)), 201)
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.projectNames[0]").value("Atlas"))
                .andExpect(jsonPath("$.projectIds.length()").value(1))
                .andExpect(jsonPath("$.version").value(0));
        var original = sql.queryForMap("select created_at, created_by from employee");
        assertThat(original).containsEntry("created_by", "manager");
        String change = person().put("name", "Kim").put("departmentId", 2).put("version", 0).toString();
        admin(json(put(EMP + "/1"), change), 200)
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.projectIds[0]").value(1));
        admin(json(put(EMP + "/1"), change), 409);
        admin(get(EMP + "/1"), 200)
                .andExpect(jsonPath("$.name").value("Kim"))
                .andExpect(jsonPath("$.departmentName").value("QA"))
                .andExpect(jsonPath("$.updatedBy").value("manager"));
        assertThat(sql.queryForMap("select created_at, created_by from employee")).isEqualTo(original);
        admin(json(put(EMP + "/1"), withProjects(1, 2)), 200)
                .andExpect(jsonPath("$.projectNames[0]").value("Maps"));
        admin(json(put(EMP + "/1"), withProjects(2)), 200)
                .andExpect(jsonPath("$.projectIds").isEmpty());
        admin(delete(EMP + "/1"), 204);
        admin(get(EMP + "/1"), 404);
        var published = ArgumentCaptor.forClass(EmployeeCreatedEvent.class);
        verify(rabbitTemplate).convertAndSend(eq(RabbitConfig.EXCHANGE),
                eq(RabbitConfig.EMPLOYEE_CREATED_KEY), published.capture());
        var event = published.getValue();
        assertThat(event.employeeId()).isEqualTo(1L);
        assertThat(event.employeeName()).isEqualTo("Kay");
        assertThat(event.email()).isEqualTo("k@example.org");
        assertThat(event.createdAt()).isNotNull();
        verifyNoMoreInteractions(rabbitTemplate);
    }

    @Test
    void conflictingEmailsAndMissingReferencesLeaveDataIntact() throws Exception {
        seedEmployees();
        var duplicate = person().put("email", "j@example.org");
        admin(json(post(EMP), duplicate.toString()), 409);
        admin(json(put(EMP + "/1"), duplicate.put("version", 0).toString()), 409);
        admin(json(put(EMP + "/99"), person().put("version", 0).toString()), 404);
        admin(delete(EMP + "/99"), 404);
        for (String bad : new String[]{withProjects(0, 1, 99),
                person().put("version", 0).put("departmentId", 99).toString()}) {
            admin(json(post(EMP), bad), 404);
            admin(json(put(EMP + "/1"), bad), 404);
        }
        admin(get(EMP + "/1"), 200).andExpect(jsonPath("$.name").value("Anna"));
        assertThat(sql.queryForObject("select count(*) from employee", Integer.class)).isEqualTo(3);
        verifyNoInteractions(rabbitTemplate);
    }

    @ParameterizedTest
    @CsvSource({"name,null", "name,'\"\"'", "email,'\"bad\"'", "email,null", "salary,-1", "salary,null",
            "departmentId,-1", "departmentId,null", "projectIds,[0]", "projectIds,[null]"})
    void rejectsInvalidFieldOnCreateAndUpdate(String field, String value) throws Exception {
        var body = person();
        body.set(field, mapper.readTree(value));
        admin(json(post(EMP), body.toString()), 400);
        admin(json(put(EMP + "/1"), body.put("version", 0).toString()), 400);
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void rejectsMalformedInput() throws Exception {
        admin(json(post(EMP), "{"), 400);
        admin(json(post(EMP), "{}"), 400);
        admin(get(EMP + "/abc"), 400);
        admin(get("/api/unknown"), 404);
    }

    @ParameterizedTest
    @ValueSource(strings = {EMP, DEP, PRJ})
    void versionMustBePresentAndNonnegative(String path) throws Exception {
        var body = path.equals(EMP) ? person() : mapper.createObjectNode().put("name", "New");
        String item = path + "/1";
        for (String payload : new String[]{body.toString(), body.putNull("version").toString(),
                body.put("version", -1).toString()}) {
            admin(json(put(item), payload), 400).andExpect(jsonPath("$.fieldErrors.version").exists());
        }
    }

    @ParameterizedTest
    @CsvSource({"'',3,Anna", "name=ANn,2,Anna", "departmentId=1,2,Anna",
            "name=ann&departmentId=2,1,Joanna", "page=1,3,Joanna"})
    void filteredPages(String query, int total, String first) throws Exception {
        seedEmployees();
        admin(get(EMP + "?size=1&sort=id&" + query), 200)
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value(first))
                .andExpect(jsonPath("$.totalElements").value(total))
                .andExpect(jsonPath("$.totalPages").value(total))
                .andExpect(jsonPath("$.last").value(total == 1));
    }

    @ParameterizedTest
    @CsvSource({"salary?salary=200,Joanna", "salaryMin?minSalary=200,Ben",
            "salaryMax?maxSalary=200,Anna", "salaryRange?minSalary=200&maxSalary=200,Joanna",
            "salary?salary=201,", "salaryMin?minSalary=300,", "salaryMax?maxSalary=100,",
            "salaryRange?minSalary=1&maxSalary=99,"})
    void salaryBoundaries(String path, String match) throws Exception {
        seedEmployees();
        var result = admin(get(EMP + "/" + path), 200);
        if (match == null) result.andExpect(jsonPath("$").isEmpty());
        else result.andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].name").value(match));
    }

    @Test
    void databaseRejectsDetachedStaleWrite(@Autowired EmployeeRepository employees) {
        seedEmployees();
        var stale = employees.findById(1L).orElseThrow();
        var current = employees.findById(1L).orElseThrow();
        current.setName("Winner");
        employees.saveAndFlush(current);
        stale.setName("Loser");
        assertThatThrownBy(() -> employees.saveAndFlush(stale))
                .isInstanceOf(OptimisticLockingFailureException.class);
        assertThat(employees.findById(1L).orElseThrow().getName()).isEqualTo("Winner");
    }
}
