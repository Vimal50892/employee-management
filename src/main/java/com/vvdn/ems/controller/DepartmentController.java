package com.vvdn.ems.controller;

import com.vvdn.ems.dto.DepartmentRequest;
import com.vvdn.ems.dto.DepartmentResponse;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.service.DepartmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import com.vvdn.ems.dto.Update;
import org.springframework.validation.annotation.Validated;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name="Department",description="Manages departments")
@RestController
@RequestMapping("/api/departments")
public class DepartmentController {
    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService){
        this.departmentService=departmentService;
    }

    @GetMapping
    @Operation(summary = "List departments", description = "Returns all departments")
    public ResponseEntity<List<DepartmentResponse>> getAll(){
        return ResponseEntity.ok(departmentService.getAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get department", description = "Returns a department by ID")
    public ResponseEntity<DepartmentResponse> getById(@PathVariable Long id){
        return ResponseEntity.ok(departmentService.getDepartmentById(id));
    }

    @GetMapping("/name/{name}")
    @Operation(summary = "Find department by name", description = "Returns a department by its name")
    public ResponseEntity<DepartmentResponse> getByName(@PathVariable String name){
        return ResponseEntity.ok(departmentService.getDepartmentByName(name));
    }

    @GetMapping("/{id}/employees")
    @Operation(summary = "List department employees", description = "Returns employees assigned to a department")
    public ResponseEntity<List<EmployeeResponse>> getDepartmentEmployees(@PathVariable Long id){
        return ResponseEntity.ok(departmentService.getEmployeesByDepartment(id));
    }

    @PostMapping
    @Operation(summary = "Create department", description = "Creates a department")
    public ResponseEntity<DepartmentResponse> addDepartment(@Valid @RequestBody DepartmentRequest departmentRequest){
        return new ResponseEntity<>(departmentService.addDepartment(departmentRequest),HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update department", description = "Updates a department by ID")
    public ResponseEntity<DepartmentResponse> updateDepartment(@PathVariable Long id,@Validated(Update.class) @RequestBody DepartmentRequest departmentRequest){
        return new ResponseEntity<>(departmentService.updateDepartment(id,departmentRequest),HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete department", description = "Deletes a department by ID")
    public ResponseEntity<Void> deleteDepartment(@PathVariable Long id){
        departmentService.deleteDepartment(id);
        return ResponseEntity.noContent().build();
    }
}
