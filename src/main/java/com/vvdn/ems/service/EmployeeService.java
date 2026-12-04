package com.vvdn.ems.service;


import com.vvdn.ems.dto.EmployeeRequest;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.exception.DuplicateResourceException;
import com.vvdn.ems.exception.ResourceNotFoundException;
import com.vvdn.ems.mapper.EmployeeMapper;
import com.vvdn.ems.model.Employee;
import com.vvdn.ems.repository.EmployeeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmployeeService {
    private final EmployeeRepository employeeRepository;
    private final EmployeeMapper employeeMapper;
    public EmployeeService(EmployeeRepository employeeRepository,EmployeeMapper employeeMapper){
        this.employeeRepository=employeeRepository;
        this.employeeMapper=employeeMapper;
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
        List<EmployeeResponse> employees=employeeMapper.toResponses(employeeRepository.getEmployeesByDepartmentContainingIgnoreCase(department));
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

    public EmployeeResponse saveEmployee(EmployeeRequest employee){
        Employee employeeToSave=employeeMapper.toEntity(employee);
        if(employeeRepository.existsEmployeesByEmail(employeeToSave.getEmail())){
            throw new DuplicateResourceException("Employee with same Email already exist");
        }
        Employee savedEmployee=employeeRepository.save(employeeToSave);
        return employeeMapper.toResponse(savedEmployee);
    }

    public EmployeeResponse updateEmployee(Long id, EmployeeRequest newEmployee) {
        Employee employee = employeeRepository.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Employee not found with ID:"+id)
        );
        if(employeeRepository.existsEmployeesByEmail(newEmployee.email()) && !(employeeRepository.getEmployeesByEmail(newEmployee.email()).getId().equals(id))){
            throw new DuplicateResourceException("Employee with same Email already exist");
        }
        employeeMapper.updateEntity(newEmployee, employee);
        Employee updatedEmployee = employeeRepository.save(employee);
        return employeeMapper.toResponse(updatedEmployee);
    }

    public void deleteEmployee(Long id){
        EmployeeResponse employee=findById(id);
        employeeRepository.delete(employeeMapper.ResponsetoEntity(employee));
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
