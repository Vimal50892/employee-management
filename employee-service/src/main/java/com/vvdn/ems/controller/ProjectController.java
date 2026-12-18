package com.vvdn.ems.controller;

import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.dto.ProjectRequest;
import com.vvdn.ems.dto.ProjectResponse;
import com.vvdn.ems.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import com.vvdn.ems.dto.Update;
import org.springframework.validation.annotation.Validated;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Project",description = "Manages projects")
@RestController
@RequestMapping("/api")
public class ProjectController {
    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping("/projects")
    @Operation(summary = "List projects", description = "Returns all projects")
    public ResponseEntity<List<ProjectResponse>> getAll() {
        return ResponseEntity.ok(projectService.findAll());
    }

    @GetMapping("/projects/{id}")
    @Operation(summary = "Get project", description = "Returns a project by ID")
    public ResponseEntity<ProjectResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(projectService.findById(id));
    }

    @PostMapping("/projects")
    @Operation(summary = "Create project", description = "Creates a project")
    public ResponseEntity<ProjectResponse> create(@Valid @RequestBody ProjectRequest request) {
        return new ResponseEntity<>(projectService.create(request), HttpStatus.CREATED);
    }

    @PutMapping("/projects/{id}")
    @Operation(summary = "Update project", description = "Updates a project by ID")
    public ResponseEntity<ProjectResponse> update(@PathVariable Long id, @Validated(Update.class) @RequestBody ProjectRequest request) {
        return ResponseEntity.ok(projectService.update(id, request));
    }

    @DeleteMapping("/projects/{id}")
    @Operation(summary = "Delete project", description = "Deletes a project by ID")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        projectService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/employees/{id}/projects/{projectId}")
    @Operation(summary = "Assign employee to project", description = "Assigns an employee to a project")
    public ResponseEntity<EmployeeResponse> assignEmployee(@PathVariable Long id, @PathVariable Long projectId) {
        return ResponseEntity.ok(projectService.assignEmployee(id, projectId));
    }

    @DeleteMapping("/employees/{id}/projects/{projectId}")
    @Operation(summary = "Remove employee from project", description = "Removes an employee from a project")
    public ResponseEntity<EmployeeResponse> removeEmployee(@PathVariable Long id, @PathVariable Long projectId) {
        return ResponseEntity.ok(projectService.removeEmployee(id, projectId));
    }
}
