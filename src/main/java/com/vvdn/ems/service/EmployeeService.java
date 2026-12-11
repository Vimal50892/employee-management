package com.vvdn.ems.service;


import com.vvdn.ems.dto.EmployeeRequest;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.dto.PageResponse;
import com.vvdn.ems.exception.DuplicateResourceException;
import com.vvdn.ems.exception.ResourceNotFoundException;
import com.vvdn.ems.mapper.EmployeeMapper;
import com.vvdn.ems.model.Department;
import com.vvdn.ems.model.Employee;
import com.vvdn.ems.model.Projects;
import com.vvdn.ems.repository.DepartmentRepository;
import com.vvdn.ems.repository.EmployeeRepository;
import com.vvdn.ems.repository.ProjectRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

@Slf4j
@Service
@Transactional(readOnly = true)
public class EmployeeService {
    private final EmployeeRepository employeeRepository;
    private final EmployeeMapper employeeMapper;
    private final DepartmentRepository departmentRepository;
    private final ProjectRepository projectRepository;

    public EmployeeService(EmployeeRepository employeeRepository,EmployeeMapper employeeMapper, DepartmentRepository departmentRepository, ProjectRepository projectRepository){
        this.employeeRepository=employeeRepository;
        this.employeeMapper=employeeMapper;
        this.departmentRepository=departmentRepository;
        this.projectRepository=projectRepository;
    }

    public PageResponse<EmployeeResponse> getEmployees(String name, Long departmentId, Pageable pageable){
        Page<Employee> employees;
        if(name!=null && departmentId!=null){
            employees=employeeRepository.findByNameContainingIgnoreCaseAndDepartmentId(name,departmentId,pageable);
        }
        else if(name!=null){
            employees=employeeRepository.findByNameContainingIgnoreCase(name,pageable);
        }
        else if(departmentId!=null){
            employees=employeeRepository.findByDepartmentId(departmentId,pageable);
        }
        else{
            employees=employeeRepository.findAll(pageable);
        }
        return PageResponse.of(employees,employeeMapper::toResponse);
    }

    public EmployeeResponse findById(Long id){
        return employeeMapper.toResponse(employeeRepository.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("No employee found for ID="+id)
        ));
    }

    public List<EmployeeResponse> findBySalary(Double salary){
        List<EmployeeResponse> employees=employeeMapper.toResponses(employeeRepository.findBySalary(salary));
        if(employees.isEmpty()){
            throw new ResourceNotFoundException("No employee found for Salary="+salary);
        }
        return employees;
    }

    public List<EmployeeResponse> findBySalaryLessThan(Double maxSalary){
        List<EmployeeResponse> employees=employeeMapper.toResponses(employeeRepository.findBySalaryLessThan(maxSalary));
        if(employees.isEmpty()){
            throw new ResourceNotFoundException("No employee found for Salary<"+maxSalary);
        }
        return employees;
    }

    public List<EmployeeResponse> findBySalaryMoreThan(Double minSalary){
        List<EmployeeResponse> employees=employeeMapper.toResponses(employeeRepository.findBySalaryGreaterThan(minSalary));
        if(employees.isEmpty()){
            throw new ResourceNotFoundException("No employee found for Salary>"+minSalary);
        }
        return employees;
    }

    public List<EmployeeResponse> findBySalaryBetween(Double minSalary,Double maxSalary){
        List<EmployeeResponse> employees=employeeMapper.toResponses(employeeRepository.findBySalaryBetween(minSalary,maxSalary));
        if(employees.isEmpty()){
            throw new ResourceNotFoundException("No employee found with salary in range:("+minSalary+","+maxSalary+")");
        }
        return employees;
    }

    @Transactional
    public EmployeeResponse saveEmployee(EmployeeRequest employee){
        Employee employeeToSave=employeeMapper.toEntity(employee);
        Department department = departmentRepository.findById(employee.departmentId()).orElseThrow(
                () -> new ResourceNotFoundException("Department not found with ID:"+employee.departmentId())
        );
        employeeToSave.setDepartment(department);
        employeeToSave.getProjects().addAll(findProjects(employee.projectIds()));
        if(employeeRepository.existsByEmail(employeeToSave.getEmail())){
            throw new DuplicateResourceException("Employee with same Email already exist");
        }
        Employee savedEmployee=employeeRepository.save(employeeToSave);
        log.info("Created employee with ID={}",savedEmployee.getId());
        return employeeMapper.toResponse(savedEmployee);
    }

    @Transactional
    public EmployeeResponse updateEmployee(Long id, EmployeeRequest newEmployee) {
        Employee employee = employeeRepository.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Employee not found with ID:"+id)
        );
        Department department = departmentRepository.findById(newEmployee.departmentId()).orElseThrow(
                () -> new ResourceNotFoundException("Department not found with ID:"+newEmployee.departmentId())
        );
        if(employeeRepository.existsByEmailAndIdNot(newEmployee.email(),id)){
            throw new DuplicateResourceException("Employee with same Email already exist");
        }
        employeeMapper.updateEntity(newEmployee, employee);
        employee.setDepartment(department);
        employee.getProjects().clear();
        employee.getProjects().addAll(findProjects(newEmployee.projectIds()));
        Employee updatedEmployee = employeeRepository.save(employee);
        log.info("Updated employee with ID={}",updatedEmployee.getName());
        return employeeMapper.toResponse(updatedEmployee);
    }

    private Set<Projects> findProjects(List<Long> projectIds) {
        Set<Projects> projects = new HashSet<>();
        if (projectIds == null) {
            return projects;
        }
        for (Long projectId : projectIds) {
            projects.add(projectRepository.findById(projectId).orElseThrow(
                    () -> new ResourceNotFoundException("Project not found with ID:" + projectId)
            ));
        }
        return projects;
    }

    @Transactional
    public void deleteEmployee(Long id){
        employeeRepository.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Employee not found with ID:"+id)
        );
        employeeRepository.deleteById(id);
        log.info("Deleted employee with ID={}",id);
    }
}
