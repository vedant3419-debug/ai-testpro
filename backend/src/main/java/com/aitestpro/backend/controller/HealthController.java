package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.HealthResponse;
import com.aitestpro.backend.service.HealthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for health checks.
 *
 * Architecture layer: Controller → Service → DataSource (DB).
 * The desktop app will call GET /api/health to verify connectivity.
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping("/health")
    public ResponseEntity<HealthResponse> health() {
        HealthResponse response = healthService.check();
        if ("UP".equals(response.getStatus())) {
            return ResponseEntity.ok(response);
        }
        return ResponseEntity.status(503).body(response);
    }
}
