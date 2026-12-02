package com.vvdn.ems.repository;

import com.vvdn.ems.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee,Long> {

    public Employee getEmployeesById(Long id);
    public List<Employee> getEmployeesByName(String name);
    public List<Employee> getEmployeesByDepartment(String department);
    public List<Employee> getEmployeesBySalary(Double salary);
}
