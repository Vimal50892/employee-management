package com.vvdn.ems.repository;

import com.vvdn.ems.model.Department;
import com.vvdn.ems.model.Employee;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee,Long> {

    @Override
    @EntityGraph(attributePaths = {"department", "projects"})
    List<Employee> findAll();

    @Override
    @EntityGraph(attributePaths = {"department", "projects"})
    Optional<Employee> findById(Long id);

    @EntityGraph(attributePaths = {"department", "projects"})
    Optional<Employee> getEmployeesById(Long id);

    @EntityGraph(attributePaths = {"department", "projects"})
    List<Employee> getEmployeesByNameContainingIgnoreCase(String name);

    @EntityGraph(attributePaths = {"department", "projects"})
    List<Employee> getEmployeesByDepartment_NameContainingIgnoreCase(String departmentName);

    @EntityGraph(attributePaths = {"department", "projects"})
    List<Employee> getEmployeesBySalary(Double salary);

    @EntityGraph(attributePaths = {"department", "projects"})
    List<Employee> getEmployeesBySalaryLessThan(Double minSalary);

    @EntityGraph(attributePaths = {"department", "projects"})
    List<Employee> getEmployeesBySalaryGreaterThan(Double maxSalary);

    @EntityGraph(attributePaths = {"department", "projects"})
    List<Employee> getEmployeesBySalaryBetween(Double minSalary,Double maxSalary);
    boolean existsEmployeeByEmailAndIdNot(String email,Long id);
    boolean existsByEmail(String email);
    boolean existsEmployeeByDepartment(Department department);
}
