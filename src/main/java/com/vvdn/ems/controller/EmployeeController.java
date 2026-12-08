package com.vvdn.ems.controller;

import com.vvdn.ems.dto.EmployeeRequest;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.dto.PageResponse;
import com.vvdn.ems.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Pageable;
import java.util.List;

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
    public ResponseEntity<PageResponse<EmployeeResponse>> getAll(
            @RequestParam(required=false) String name,
            @RequestParam(required=false) Long departmentId,
            @PageableDefault(
                size=10, sort="name", direction= Sort.Direction.ASC
            ) Pageable pageable
    ){
        return new ResponseEntity<>(employeeService.getEmployees(name,departmentId,pageable),HttpStatus.OK);
    }

    @GetMapping("/salaryRange")
    public ResponseEntity<List<EmployeeResponse>> getBySalaryRange(
            @RequestParam(required=false) Double minSalary,@RequestParam(required=false) Double maxSalary
    ){
        return new ResponseEntity<>(employeeService.findBySalaryBetween(minSalary,maxSalary),HttpStatus.OK);
    }

    @GetMapping("/salaryMin")
    public ResponseEntity<List<EmployeeResponse>> getByMinSalary(@RequestParam(required=false) Double minSalary){
        return new ResponseEntity<>(employeeService.findBySalaryMoreThan(minSalary),HttpStatus.OK);
    }

    @GetMapping("/salaryMax")
    public ResponseEntity<List<EmployeeResponse>> getBeMaxSalary(@RequestParam(required=false) Double maxSalary){
        return new ResponseEntity<>(employeeService.findBySalaryLessThan(maxSalary),HttpStatus.OK);
    }

    @GetMapping("/salary")
    public ResponseEntity<List<EmployeeResponse>> getBySalary(@RequestParam(required=false) Double salary){
        return new ResponseEntity<>(employeeService.findBySalary(salary),HttpStatus.OK);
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
