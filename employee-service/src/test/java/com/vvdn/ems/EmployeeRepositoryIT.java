package com.vvdn.ems;


import com.vvdn.ems.config.JpaAuditingConfig;
import com.vvdn.ems.model.Department;
import com.vvdn.ems.model.Employee;
import com.vvdn.ems.repository.DepartmentRepository;
import com.vvdn.ems.repository.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace= AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, JpaAuditingConfig.class})
public class EmployeeRepositoryIT {

    @Autowired
    EmployeeRepository employeeRepository;
    @Autowired
    DepartmentRepository departmentRepository;

    @Test
    void searchByNameIgnoreCase(){
        Department dept=new Department();
        dept.setName("Software");
        departmentRepository.save(dept);

        Employee emp=new Employee();
        emp.setName("Vimal");
        emp.setSalary(50000.0);
        emp.setEmail("vimalkrishna@example.com");
        emp.setDepartment(dept);
        employeeRepository.save(emp);

        Page<Employee> result=employeeRepository.findByNameContainingIgnoreCase("Vimal", PageRequest.of(0,10));

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getEmail()).isEqualTo("vimalkrishna@example.com");
    }
}
