package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.automation.SmokeTestResponse;
import com.aitestpro.backend.service.SmokeTestService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/smoke-runs")
public class SmokeRunController {

    private final SmokeTestService smokeTestService;

    public SmokeRunController(SmokeTestService smokeTestService) {
        this.smokeTestService = smokeTestService;
    }

    @GetMapping("/{runId}")
    public SmokeTestResponse getRun(@PathVariable Long runId) {
        return smokeTestService.getRun(runId);
    }
}
