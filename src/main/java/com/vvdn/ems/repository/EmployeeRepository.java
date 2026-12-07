package com.vvdn.ems.repository;

import com.vvdn.ems.model.Department;
import com.vvdn.ems.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee,Long> {

    Optional<Employee> getEmployeesById(Long id);
    List<Employee> getEmployeesByNameContainingIgnoreCase(String name);
    List<Employee> getEmployeesByDepartment_NameContainingIgnoreCase(String departmentName);
    List<Employee> getEmployeesBySalary(Double salary);
    List<Employee> getEmployeesBySalaryLessThan(Double minSalary);
    List<Employee> getEmployeesBySalaryGreaterThan(Double maxSalary);
    List<Employee> getEmployeesBySalaryBetween(Double minSalary,Double maxSalary);
    boolean existsEmployeeByEmailAndIdNot(String email,Long id);
    boolean existsByEmail(String email);
    boolean existsEmployeeByDepartment(Department department);
    List<Employee> findByDepartment_Id(Long departmentId);
}
