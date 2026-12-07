package com.vvdn.ems.controller;

import com.vvdn.ems.dto.EmployeeRequest;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/*

Clean up the search functionality in getByField() method in controller. Implement Specifications
Write tests
Clean up configuration and other files

 */

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    
    private final EmployeeService employeeService;
    
    public EmployeeController(EmployeeService employeeService){
        this.employeeService=employeeService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id){
        EmployeeResponse employeeResponse=employeeService.findById(id);
        if(employeeResponse!=null){
            return new ResponseEntity<>(employeeResponse,HttpStatus.OK);
        }
        return new ResponseEntity<>("Employee not found",HttpStatus.NOT_FOUND);
    }

    @GetMapping
    public ResponseEntity<List<EmployeeResponse>> getByField(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String department,
            @RequestParam(required=false) Double salary,
            @RequestParam(required=false) Double minSalary,
            @RequestParam(required=false) Double maxSalary
    ){
        if(name!=null) {
            List<EmployeeResponse> employees=employeeService.findByName(name);
            return new ResponseEntity<>(employees,HttpStatus.OK);
        }
        if(department!=null) {
            List<EmployeeResponse> employees=employeeService.findByDept(department);
            return new ResponseEntity<>(employees,HttpStatus.OK);
        }
        if(salary!=null) {
            List<EmployeeResponse> employees=employeeService.findBySalary(salary);
            return new ResponseEntity<>(employees,HttpStatus.OK);
        }
        if(minSalary!=null && maxSalary!=null){
            List<EmployeeResponse> employees=employeeService.findBySalaryBetween(minSalary,maxSalary);
            return new ResponseEntity<>(employees,HttpStatus.OK);
        }
        else if(minSalary!=null){
            List<EmployeeResponse> employees=employeeService.findBySalaryMoreThan(minSalary);
            return new ResponseEntity<>(employees,HttpStatus.OK);
        }
        else if(maxSalary!=null){
            List<EmployeeResponse> employees=employeeService.findBySalaryLessThan(maxSalary);
            return new ResponseEntity<>(employees,HttpStatus.OK);
        }
        return new ResponseEntity<>(employeeService.findAll(),HttpStatus.OK);
    }

    @PostMapping
    public ResponseEntity<EmployeeResponse> addEmployee(@Valid @RequestBody EmployeeRequest employee){
        EmployeeResponse newEmployee=employeeService.saveEmployee(employee);
        return new ResponseEntity<>(newEmployee, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmployeeResponse> updateEmployee(@PathVariable Long id,@Valid @RequestBody EmployeeRequest newEmployee){
        return ResponseEntity.ok(employeeService.updateEmployee(id,newEmployee));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteEmployee(@PathVariable Long id){
        employeeService.deleteEmployee(id);
        return new ResponseEntity<>("Employee removed successfully",HttpStatus.NO_CONTENT);
    }
}
