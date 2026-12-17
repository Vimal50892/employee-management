package com.vvdn.ems.controller;

import com.vvdn.ems.dto.EmployeeRequest;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.dto.PageResponse;
import com.vvdn.ems.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import com.vvdn.ems.dto.Update;
import org.springframework.validation.annotation.Validated;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Pageable;
import java.util.List;

@Tag(name = "Employee",description = "Manage employees")
@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    
    private final EmployeeService employeeService;
    
    public EmployeeController(EmployeeService employeeService){
        this.employeeService=employeeService;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get employee", description = "Returns an employee by ID")
    public ResponseEntity<?> getById(@PathVariable Long id){
        EmployeeResponse employeeResponse=employeeService.findById(id);
        if(employeeResponse!=null){
            return new ResponseEntity<>(employeeResponse,HttpStatus.OK);
        }
        return new ResponseEntity<>("Employee not found",HttpStatus.NOT_FOUND);
    }

    @GetMapping
    @Operation(summary = "List employees", description = "Returns employees filtered by name or department, sorted and paginated")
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
    @Operation(summary = "Find employees by salary range", description = "Returns employees with salary in the given range")
    public ResponseEntity<List<EmployeeResponse>> getBySalaryRange(
            @RequestParam(required=false) Double minSalary,@RequestParam(required=false) Double maxSalary
    ){
        return new ResponseEntity<>(employeeService.findBySalaryBetween(minSalary,maxSalary),HttpStatus.OK);
    }

    @GetMapping("/salaryMin")
    @Operation(summary = "Find employees by minimum salary", description = "Returns employees with salary greater than the given amount")
    public ResponseEntity<List<EmployeeResponse>> getByMinSalary(@RequestParam(required=false) Double minSalary){
        return new ResponseEntity<>(employeeService.findBySalaryMoreThan(minSalary),HttpStatus.OK);
    }

    @GetMapping("/salaryMax")
    @Operation(summary = "Find employees by maximum salary", description = "Returns employees with salary less than the given amount")
    public ResponseEntity<List<EmployeeResponse>> getBeMaxSalary(@RequestParam(required=false) Double maxSalary){
        return new ResponseEntity<>(employeeService.findBySalaryLessThan(maxSalary),HttpStatus.OK);
    }

    @GetMapping("/salary")
    @Operation(summary = "Find employees by salary", description = "Returns employees with salary equal to the given amount")
    public ResponseEntity<List<EmployeeResponse>> getBySalary(@RequestParam(required=false) Double salary){
        return new ResponseEntity<>(employeeService.findBySalary(salary),HttpStatus.OK);
    }

    @PostMapping
    @Operation(summary = "Create employee", description = "Creates an employee")
    public ResponseEntity<EmployeeResponse> addEmployee(@Valid @RequestBody EmployeeRequest employee){
        EmployeeResponse newEmployee=employeeService.saveEmployee(employee);
        return new ResponseEntity<>(newEmployee, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update employee", description = "Updates an employee by ID")
    public ResponseEntity<EmployeeResponse> updateEmployee(@PathVariable Long id,@Validated(Update.class) @RequestBody EmployeeRequest newEmployee){
        return ResponseEntity.ok(employeeService.updateEmployee(id,newEmployee));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete employee", description = "Deletes an employee by ID")
    public ResponseEntity<?> deleteEmployee(@PathVariable Long id){
        employeeService.deleteEmployee(id);
        return ResponseEntity.noContent().build();
    }
}
