package com.vvdn.ems.controller;

import com.vvdn.ems.dto.EmployeeRequest;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.service.EmployeeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class EmployeeController {
    
    private final EmployeeService employeeService;
    
    public EmployeeController(EmployeeService employeeService){
        this.employeeService=employeeService;
    }

    @GetMapping("/employees/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id){
        EmployeeResponse employeeResponse=employeeService.findById(id);
        if(employeeResponse!=null){
            return new ResponseEntity<>(employeeResponse,HttpStatus.OK);
        }
        return new ResponseEntity<>("Employee not found",HttpStatus.NOT_FOUND);
    }

    @GetMapping("/employees")
    public ResponseEntity<List<EmployeeResponse>> getByField(
            @RequestParam(required = false) String name,
            @RequestParam(required=false) String department,
            @RequestParam(required=false) Double salary,
            @RequestParam(required=false) Double minSalary,
            @RequestParam(required=false) Double maxSalary
    ){
        if(name!=null) {
            List<EmployeeResponse> employees=employeeService.findByName(name);
            if(!employees.isEmpty()){
                return new ResponseEntity<>(employees,HttpStatus.OK);
            }
        }
        if(department!=null) {
            List<EmployeeResponse> employees=employeeService.findByDept(department);
            if(!employees.isEmpty()){
                return new ResponseEntity<>(employees,HttpStatus.OK);
            }
        }
        if(salary!=null) {
            List<EmployeeResponse> employees=employeeService.findBySalary(salary);
            if(!employees.isEmpty()){
                return new ResponseEntity<>(employees,HttpStatus.OK);
            }
        }
        if(minSalary!=null && maxSalary!=null){
            List<EmployeeResponse> employees=employeeService.findBySalaryBetween(minSalary,maxSalary);
            if(!employees.isEmpty()){
                return new ResponseEntity<>(employees,HttpStatus.OK);
            }
        }
        else if(minSalary!=null){
            List<EmployeeResponse> employees=employeeService.findBySalaryMoreThan(minSalary);
            if(!employees.isEmpty()){
                return new ResponseEntity<>(employees,HttpStatus.OK);
            }
        }
        else if(maxSalary!=null){
            List<EmployeeResponse> employees=employeeService.findBySalaryLessThan(maxSalary);
            if(!employees.isEmpty()){
                return new ResponseEntity<>(employees,HttpStatus.OK);
            }
        }
        return new ResponseEntity<>(employeeService.findAll(),HttpStatus.OK);
    }

    @PostMapping("/employees")
    public ResponseEntity<EmployeeResponse> addEmployee(@RequestBody EmployeeRequest employee){
        EmployeeResponse newEmployee=employeeService.saveEmployee(employee);
        return new ResponseEntity<>(newEmployee, HttpStatus.CREATED);
    }

    @PutMapping("/employees/{id}")
    public ResponseEntity<EmployeeResponse> updateEmployee(@PathVariable Long id,@RequestBody EmployeeRequest newEmployee){
        return ResponseEntity.ok(employeeService.updateEmployee(id,newEmployee));
    }

    @DeleteMapping("/employees/{id}")
    public ResponseEntity<?> deleteEmployee(@PathVariable Long id){
        employeeService.deleteEmployee(id);
        return new ResponseEntity<>("Employee removed successfully",HttpStatus.OK);
    }
    
}
