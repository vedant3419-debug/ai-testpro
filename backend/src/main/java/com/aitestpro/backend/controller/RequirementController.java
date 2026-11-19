package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.requirement.CreateRequirementRequest;
import com.aitestpro.backend.dto.requirement.RequirementHistoryResponse;
import com.aitestpro.backend.dto.requirement.RequirementResponse;
import com.aitestpro.backend.dto.requirement.UpdateRequirementRequest;
import com.aitestpro.backend.service.RequirementService;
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

@RestController
@RequestMapping("/api/requirements")
public class RequirementController {

    private final RequirementService requirementService;

    public RequirementController(RequirementService requirementService) {
        this.requirementService = requirementService;
    }

    @PostMapping
    public ResponseEntity<RequirementResponse> create(@Valid @RequestBody CreateRequirementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requirementService.create(request));
    }

    @GetMapping
    public List<RequirementResponse> listByProject(@RequestParam Long projectId) {
        return requirementService.listByProject(projectId);
    }

    @GetMapping("/{id}")
    public RequirementResponse get(@PathVariable Long id) {
        return requirementService.getById(id);
    }

    @PutMapping("/{id}")
    public RequirementResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRequirementRequest request
    ) {
        return requirementService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        requirementService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/history")
    public List<RequirementHistoryResponse> history(@PathVariable Long id) {
        return requirementService.listHistory(id);
    }
}
