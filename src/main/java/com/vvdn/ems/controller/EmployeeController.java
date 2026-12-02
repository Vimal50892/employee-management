package com.vvdn.ems.controller;

import com.vvdn.ems.model.Employee;
import com.vvdn.ems.service.EmployeeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ems")
public class EmployeeController {
    
    private final EmployeeService employeeService;
    
    public EmployeeController(EmployeeService employeeService){
        this.employeeService=employeeService;
    }

    @GetMapping
    public List<Employee> getAll(){
        return employeeService.findAll();
    }

    @GetMapping("/searchId/{id}")
    public Employee getById(@PathVariable Long id){
        return employeeService.findById(id);
    }

    @GetMapping("/searchName/{name}")
    public List<Employee> getByName(@PathVariable String name){
        return employeeService.findByName(name);
    }

    @GetMapping("/searchDept/{dept}")
    public List<Employee> getByDept(@PathVariable String dept){
        return employeeService.findByDept(dept);
    }

    // Implement salary greater than and less than functionality

    @GetMapping("/searchSalary/{salary}")
    public List<Employee> getBySalary(@PathVariable Double salary){
        return employeeService.findBySalary(salary);
    }

    @PostMapping("/create")
    public ResponseEntity<Employee> addEmployee(@RequestBody Employee employee){
        Employee newEmployee=employeeService.saveEmployee(employee);
        return new ResponseEntity<>(newEmployee, HttpStatus.CREATED);
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<Employee> updateEmployee(@PathVariable Long id,@RequestBody Employee newEmployee){
        Employee employee=employeeService.findById(id);
        employee.setName(newEmployee.getName());
        employee.setDepartment(newEmployee.getDepartment());
        employee.setEmail(newEmployee.getEmail());
        employee.setSalary(newEmployee.getSalary());
        Employee updatedEmployee=employeeService.saveEmployee(employee);
        return ResponseEntity.ok(updatedEmployee);
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> deleteEmployee(@PathVariable Long id){
        Employee employee=employeeService.findById(id);
        employeeService.deleteEmployee(employee);
        return new ResponseEntity<>("Employee removed successfully",HttpStatus.OK);
    }
    
}
