package com.vvdn.ems.repository;

import com.vvdn.ems.model.Department;
import com.vvdn.ems.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department,Long> {
    boolean existsByName(String name);
    Optional<Department> findDepartmentById(Long id);
    boolean existsDepartmentByNameAndIdNot(String name,Long id);
    Optional<Department> findDepartmentByName(String name);
    @Query("select distinct e from Department d join d.employees e " +
            "left join fetch e.department left join fetch e.projects where d.id = :id")
    List<Employee> findEmployeesByDepartment(@Param("id") Long id);
}
