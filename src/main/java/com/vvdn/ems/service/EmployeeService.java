package com.vvdn.ems.service;


import com.vvdn.ems.dto.EmployeeRequest;
import com.vvdn.ems.dto.EmployeeResponse;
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
        return employeeMapper.toResponses(employeeRepository.findAll());
    }

    public EmployeeResponse findById(Long id){
        return employeeMapper.toResponse(employeeRepository.getEmployeesById(id));
    }

    public List<EmployeeResponse> findByName(String name){
        return employeeMapper.toResponses(employeeRepository.getEmployeesByNameContainingIgnoreCase(name));
    }

    public List<EmployeeResponse> findByDept(String department){
        return employeeMapper.toResponses(employeeRepository.getEmployeesByDepartmentContainingIgnoreCase(department));
    }

    public List<EmployeeResponse> findBySalary(Double salary){
        return employeeMapper.toResponses(employeeRepository.getEmployeesBySalary(salary));
    }

    public EmployeeResponse saveEmployee(EmployeeRequest employee){
        Employee employeeToSave=employeeMapper.toEntity(employee);
        Employee savedEmployee=employeeRepository.save(employeeToSave);
        return employeeMapper.toResponse(savedEmployee);
    }

    public EmployeeResponse updateEmployee(Long id, EmployeeRequest newEmployee) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found"));
        employeeMapper.updateEntity(newEmployee, employee);
        Employee updatedEmployee = employeeRepository.save(employee);
        return employeeMapper.toResponse(updatedEmployee);
    }

    public void deleteEmployee(Long id){
        EmployeeResponse employee=findById(id);
        employeeRepository.delete(employeeMapper.ResponsetoEntity(employee));
    }

    public List<EmployeeResponse> findBySalaryLessThan(Double maxSalary){
        return employeeMapper.toResponses(employeeRepository.getEmployeesBySalaryLessThan(maxSalary));
    }

    public List<EmployeeResponse> findBySalaryMoreThan(Double minSalary){
        return employeeMapper.toResponses(employeeRepository.getEmployeesBySalaryGreaterThan(minSalary));
    }

    public List<EmployeeResponse> findBySalaryBetween(Double minSalary,Double maxSalary){
        return employeeMapper.toResponses(employeeRepository.getEmployeesBySalaryBetween(minSalary,maxSalary));
    }
}
