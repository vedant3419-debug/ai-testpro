package com.aitestpro.backend.controller;

import com.aitestpro.backend.domain.enums.ProjectStatus;
import com.aitestpro.backend.dto.project.AssignMemberRequest;
import com.aitestpro.backend.dto.project.CreateProjectRequest;
import com.aitestpro.backend.dto.project.PermanentDeleteProjectRequest;
import com.aitestpro.backend.dto.project.ProjectMemberResponse;
import com.aitestpro.backend.dto.project.ProjectResponse;
import com.aitestpro.backend.dto.project.ProjectVerifyResponse;
import com.aitestpro.backend.dto.project.SoftDeleteProjectRequest;
import com.aitestpro.backend.dto.project.UpdateProjectRequest;
import com.aitestpro.backend.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> create(@Valid @RequestBody CreateProjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.create(request));
    }

    @GetMapping
    public List<ProjectResponse> list(@RequestParam(required = false) ProjectStatus status) {
        if (status == null) {
            return projectService.listAll();
        }
        return projectService.listByStatus(status);
    }

    @GetMapping("/deleted")
    public List<ProjectResponse> listDeleted() {
        return projectService.listDeleted();
    }

    @GetMapping("/{id}")
    public ProjectResponse get(@PathVariable Long id) {
        return projectService.getById(id);
    }

    @GetMapping("/{id}/verify")
    public ProjectVerifyResponse verify(@PathVariable Long id) {
        return projectService.verifyInDatabase(id);
    }

    @GetMapping("/{id}/related-counts")
    public Map<String, Long> relatedCounts(@PathVariable Long id) {
        projectService.findAnyProject(id);
        return projectService.relatedCounts(id);
    }

    @PutMapping("/{id}")
    public ProjectResponse update(@PathVariable Long id, @Valid @RequestBody UpdateProjectRequest request) {
        return projectService.update(id, request);
    }

    @PostMapping("/{id}/archive")
    public ProjectResponse archive(@PathVariable Long id) {
        return projectService.archive(id);
    }

    /**
     * Soft-delete (recycle bin). Requires deletedByUserId for audit.
     */
    @DeleteMapping("/{id}")
    public ProjectResponse softDelete(
            @PathVariable Long id,
            @Valid @RequestBody SoftDeleteProjectRequest request
    ) {
        return projectService.softDelete(id, request);
    }

    @PostMapping("/{id}/restore")
    public ProjectResponse restore(@PathVariable Long id) {
        return projectService.restore(id);
    }

    @DeleteMapping("/{id}/permanent")
    public ResponseEntity<Void> permanentDelete(
            @PathVariable Long id,
            @Valid @RequestBody PermanentDeleteProjectRequest request
    ) {
        projectService.permanentDelete(id, request);
        // 204 whether deleted now or already absent (idempotent for repeated clicks)
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/members")
    public List<ProjectMemberResponse> listMembers(@PathVariable Long id) {
        return projectService.listMembers(id);
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<ProjectMemberResponse> assignMember(
            @PathVariable Long id,
            @Valid @RequestBody AssignMemberRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.assignMember(id, request));
    }

    @DeleteMapping("/{id}/members/{userId}")
    public ResponseEntity<Void> removeMember(@PathVariable Long id, @PathVariable Long userId) {
        projectService.removeMember(id, userId);
        return ResponseEntity.noContent().build();
    }
}
