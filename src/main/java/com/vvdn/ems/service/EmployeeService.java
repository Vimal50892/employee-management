package com.vvdn.ems.service;


import com.vvdn.ems.dto.EmployeeRequest;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.exception.DuplicateResourceException;
import com.vvdn.ems.exception.ResourceNotFoundException;
import com.vvdn.ems.mapper.EmployeeMapper;
import com.vvdn.ems.model.Department;
import com.vvdn.ems.model.Employee;
import com.vvdn.ems.repository.DepartmentRepository;
import com.vvdn.ems.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class EmployeeService {
    private final EmployeeRepository employeeRepository;
    private final EmployeeMapper employeeMapper;
    private final DepartmentRepository departmentRepository;
    public EmployeeService(EmployeeRepository employeeRepository,EmployeeMapper employeeMapper, DepartmentRepository departmentRepository){
        this.employeeRepository=employeeRepository;
        this.employeeMapper=employeeMapper;
        this.departmentRepository=departmentRepository;
    }

    public List<EmployeeResponse> findAll(){
        List<EmployeeResponse> employees=employeeMapper.toResponses(employeeRepository.findAll());
        if(employees.isEmpty()){
            throw new ResourceNotFoundException("No employees found");
        }
        return employees;
    }

    public EmployeeResponse findById(Long id){
        return employeeMapper.toResponse(employeeRepository.getEmployeesById(id).orElseThrow(
                ()-> new ResourceNotFoundException("Employee not found with ID:"+id)
        ));
    }

    public List<EmployeeResponse> findByName(String name){
        List<EmployeeResponse> employees=employeeMapper.toResponses(employeeRepository.getEmployeesByNameContainingIgnoreCase(name));
        if(employees.isEmpty()){
            throw new ResourceNotFoundException("No employee found for name:"+name);
        }
        return employees;
    }
    public List<EmployeeResponse> findByDept(String department){
        List<EmployeeResponse> employees=employeeMapper.toResponses(employeeRepository.getEmployeesByDepartment_NameContainingIgnoreCase(department));
        if(employees.isEmpty()){
            throw new ResourceNotFoundException("No employee found for Department:"+department);
        }
        return employees;
    }
    public List<EmployeeResponse> findBySalary(Double salary){
        List<EmployeeResponse> employees=employeeMapper.toResponses(employeeRepository.getEmployeesBySalary(salary));
        if(employees.isEmpty()){
            throw new ResourceNotFoundException("No employee found for Salary="+salary);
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
        if(employeeRepository.existsByEmail(employeeToSave.getEmail())){
            throw new DuplicateResourceException("Employee with same Email already exist");
        }
        Employee savedEmployee=employeeRepository.save(employeeToSave);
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
        if(employeeRepository.existsEmployeeByEmailAndIdNot(newEmployee.email(),id)){
            throw new DuplicateResourceException("Employee with same Email already exist");
        }
        employeeMapper.updateEntity(newEmployee, employee);
        employee.setDepartment(department);
        Employee updatedEmployee = employeeRepository.save(employee);
        return employeeMapper.toResponse(updatedEmployee);
    }

    @Transactional
    public void deleteEmployee(Long id){
        employeeRepository.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Employee not found with ID:"+id)
        );
        employeeRepository.deleteById(id);
    }

    public List<EmployeeResponse> findBySalaryLessThan(Double maxSalary){
        List<EmployeeResponse> employees=employeeMapper.toResponses(employeeRepository.getEmployeesBySalaryLessThan(maxSalary));
        if(employees.isEmpty()){
            throw new ResourceNotFoundException("No employee found for Salary<"+maxSalary);
        }
        return employees;
    }

    public List<EmployeeResponse> findBySalaryMoreThan(Double minSalary){
        List<EmployeeResponse> employees=employeeMapper.toResponses(employeeRepository.getEmployeesBySalaryGreaterThan(minSalary));
        if(employees.isEmpty()){
            throw new ResourceNotFoundException("No employee found for Salary>"+minSalary);
        }
        return employees;
    }

    public List<EmployeeResponse> findBySalaryBetween(Double minSalary,Double maxSalary){
        List<EmployeeResponse> employees=employeeMapper.toResponses(employeeRepository.getEmployeesBySalaryBetween(minSalary,maxSalary));
        if(employees.isEmpty()){
            throw new ResourceNotFoundException("No employee found with salary in range:("+minSalary+","+maxSalary+")");
        }
        return employees;
    }
}
