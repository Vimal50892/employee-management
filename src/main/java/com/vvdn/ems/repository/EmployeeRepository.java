package com.vvdn.ems.repository;

import com.vvdn.ems.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee,Long> {

    Employee getEmployeesById(Long id);
    List<Employee> getEmployeesByNameContainingIgnoreCase(String name);
    List<Employee> getEmployeesByDepartmentContainingIgnoreCase(String department);
    List<Employee> getEmployeesBySalary(Double salary);
    List<Employee> getEmployeesBySalaryLessThan(Double minSalary);
    List<Employee> getEmployeesBySalaryGreaterThan(Double maxSalary);
    List<Employee> getEmployeesBySalaryBetween(Double minSalary,Double maxSalary);
}
