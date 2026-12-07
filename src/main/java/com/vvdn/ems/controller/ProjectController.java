package com.vvdn.ems.controller;

import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.dto.ProjectRequest;
import com.vvdn.ems.dto.ProjectResponse;
import com.vvdn.ems.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ProjectController {
    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping("/projects")
    public ResponseEntity<List<ProjectResponse>> getAll() {
        return ResponseEntity.ok(projectService.findAll());
    }

    @GetMapping("/projects/{id}")
    public ResponseEntity<ProjectResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(projectService.findById(id));
    }

    @PostMapping("/projects")
    public ResponseEntity<ProjectResponse> create(@Valid @RequestBody ProjectRequest request) {
        return new ResponseEntity<>(projectService.create(request), HttpStatus.CREATED);
    }

    @PutMapping("/projects/{id}")
    public ResponseEntity<ProjectResponse> update(@PathVariable Long id, @Valid @RequestBody ProjectRequest request) {
        return ResponseEntity.ok(projectService.update(id, request));
    }

    @DeleteMapping("/projects/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        projectService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/employees/{id}/projects/{projectId}")
    public ResponseEntity<EmployeeResponse> assignEmployee(@PathVariable Long id, @PathVariable Long projectId) {
        return ResponseEntity.ok(projectService.assignEmployee(id, projectId));
    }

    @DeleteMapping("/employees/{id}/projects/{projectId}")
    public ResponseEntity<EmployeeResponse> removeEmployee(@PathVariable Long id, @PathVariable Long projectId) {
        return ResponseEntity.ok(projectService.removeEmployee(id, projectId));
    }
}
