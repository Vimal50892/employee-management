package com.vvdn.ems.repository;

import com.vvdn.ems.model.Department;
import com.vvdn.ems.model.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee,Long> {

    @Override
    @EntityGraph(attributePaths = "department")
    Page<Employee> findAll(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"department", "projects"})
    Optional<Employee> findById(Long id);

    @EntityGraph(attributePaths = {"department"})
    Page<Employee> findByNameContainingIgnoreCase(String name,Pageable pageable);

    @EntityGraph(attributePaths = {"department"})
    Page<Employee> findByDepartmentId(Long departmentId,Pageable pageable);

    @EntityGraph(attributePaths = {"department"})
    Page<Employee> findByNameContainingIgnoreCaseAndDepartmentId(String name, Long departmentId, Pageable pageable);

    @EntityGraph(attributePaths = {"department", "projects"})
    List<Employee> findBySalary(Double salary);

    @EntityGraph(attributePaths = {"department", "projects"})
    List<Employee> findBySalaryLessThan(Double minSalary);

    @EntityGraph(attributePaths = {"department", "projects"})
    List<Employee> findBySalaryGreaterThan(Double maxSalary);

    @EntityGraph(attributePaths = {"department", "projects"})
    List<Employee> findBySalaryBetween(Double minSalary,Double maxSalary);
    boolean existsByEmailAndIdNot(String email,Long id);
    boolean existsByEmail(String email);
    boolean existsEmployeeByDepartment(Department department);
}
