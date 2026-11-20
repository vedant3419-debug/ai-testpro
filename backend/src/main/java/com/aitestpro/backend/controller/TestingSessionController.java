package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.session.CreateTestingSessionRequest;
import com.aitestpro.backend.dto.session.TestingSessionResponse;
import com.aitestpro.backend.dto.session.UpdateTestingSessionRequest;
import com.aitestpro.backend.service.TestingSessionService;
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
@RequestMapping("/api/testing-sessions")
public class TestingSessionController {

    private final TestingSessionService testingSessionService;

    public TestingSessionController(TestingSessionService testingSessionService) {
        this.testingSessionService = testingSessionService;
    }

    @PostMapping
    public ResponseEntity<TestingSessionResponse> create(@Valid @RequestBody CreateTestingSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(testingSessionService.create(request));
    }

    @GetMapping
    public List<TestingSessionResponse> list(@RequestParam(required = false) Long projectId) {
        if (projectId != null) {
            return testingSessionService.listByProject(projectId);
        }
        return testingSessionService.listAll();
    }

    @GetMapping("/{id}")
    public TestingSessionResponse get(@PathVariable Long id) {
        return testingSessionService.getById(id);
    }

    @PutMapping("/{id}")
    public TestingSessionResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTestingSessionRequest request
    ) {
        return testingSessionService.update(id, request);
    }

    @PostMapping("/{id}/ready-for-plan")
    public TestingSessionResponse markReadyForPlan(@PathVariable Long id) {
        return testingSessionService.markReadyForPlan(id);
    }

    @PostMapping("/{id}/cancel")
    public TestingSessionResponse cancel(@PathVariable Long id) {
        return testingSessionService.cancel(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        testingSessionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
