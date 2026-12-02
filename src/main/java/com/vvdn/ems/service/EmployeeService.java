package com.vvdn.ems.service;


import com.vvdn.ems.model.Employee;
import com.vvdn.ems.repository.EmployeeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmployeeService {
    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository){
        this.employeeRepository=employeeRepository;
    }

    public List<Employee> findAll(){
        return employeeRepository.findAll();
    }

    public Employee findById(Long id){
        return employeeRepository.getEmployeesById(id);
    }

    public List<Employee> findByName(String name){
        return employeeRepository.getEmployeesByName(name);
    }

    public List<Employee> findByDept(String department){
        return employeeRepository.getEmployeesByDepartment(department);
    }

    public List<Employee> findBySalary(Double salary){
        return employeeRepository.getEmployeesBySalary(salary);
    }

    public Employee saveEmployee(Employee employee){
        return employeeRepository.save(employee);
    }

    public void deleteEmployee(Employee employee){
        employeeRepository.delete(employee);
    }
}
