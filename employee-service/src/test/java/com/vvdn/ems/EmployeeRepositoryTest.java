package com.vvdn.ems;

import com.vvdn.ems.config.JpaAuditingConfig;
import com.vvdn.ems.model.Department;
import com.vvdn.ems.model.Employee;
import com.vvdn.ems.repository.DepartmentRepository;
import com.vvdn.ems.repository.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.assertThat;

@Import(JpaAuditingConfig.class)
@DataJpaTest(properties = {
        "spring.profiles.active=test",
        "spring.datasource.url=jdbc:h2:mem:employee_repository_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class EmployeeRepositoryTest {
    @Autowired EmployeeRepository employeeRepository;
    @Autowired DepartmentRepository departmentRepository;

    @Test
    void findByNameContainingIgnoreCase_matchesPartialNameAndPaginates() {
        Department department = departmentRepository.save(new Department("Cloud"));
        assertThat(department.getCreatedAt()).isNotNull();
        assertThat(department.getCreatedBy()).isEqualTo("SYSTEM");
        Employee vimal = new Employee("Vimal", "vimal@example.com", 75000D);
        vimal.setDepartment(department);
        employeeRepository.save(vimal);

        Employee krishna = new Employee("Krishna", "krishna@example.com", 50000D);
        krishna.setDepartment(department);
        employeeRepository.save(krishna);

        Page<Employee> result = employeeRepository.findByNameContainingIgnoreCase(
                "VIM", PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(Employee::getName)
                .containsExactly("Vimal");
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getNumber()).isZero();
    }
}
