package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.automation.SmokeTestResponse;
import com.aitestpro.backend.service.SmokeTestService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects")
public class SmokeTestController {

    private final SmokeTestService smokeTestService;

    public SmokeTestController(SmokeTestService smokeTestService) {
        this.smokeTestService = smokeTestService;
    }

    /**
     * Runs the controlled allowlisted smoke pack against the project's saved website URL.
     */
    @PostMapping("/{id}/smoke-test")
    public SmokeTestResponse runSmokeTest(@PathVariable Long id) {
        return smokeTestService.runForProject(id);
    }
}

