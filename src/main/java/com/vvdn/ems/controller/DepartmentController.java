package com.vvdn.ems.controller;

import com.vvdn.ems.dto.DepartmentRequest;
import com.vvdn.ems.dto.DepartmentResponse;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.service.DepartmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {
    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService){
        this.departmentService=departmentService;
    }

    @GetMapping
    public ResponseEntity<List<DepartmentResponse>> getAll(){
        return ResponseEntity.ok(departmentService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<DepartmentResponse> getById(@PathVariable Long id){
        return ResponseEntity.ok(departmentService.getDepartmentById(id));
    }

    @GetMapping("/name/{name}")
    public ResponseEntity<DepartmentResponse> getByName(@PathVariable String name){
        return ResponseEntity.ok(departmentService.getDepartmentByName(name));
    }

    @GetMapping("/{id}/employees")
    public ResponseEntity<List<EmployeeResponse>> getDepartmentEmployees(@PathVariable Long id){
        return ResponseEntity.ok(departmentService.getEmployeesByDepartment(id));
    }

    @PostMapping
    public ResponseEntity<DepartmentResponse> addDepartment(@Valid @RequestBody DepartmentRequest departmentRequest){
        return new ResponseEntity<>(departmentService.addDepartment(departmentRequest),HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<DepartmentResponse> updateDepartment(@PathVariable Long id,@Valid @RequestBody DepartmentRequest departmentRequest){
        return new ResponseEntity<>(departmentService.updateDepartment(id,departmentRequest),HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDepartment(@PathVariable Long id){
        departmentService.deleteDepartment(id);
        return ResponseEntity.noContent().build();
    }
}
