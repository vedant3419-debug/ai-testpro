package com.aitestpro.backend.controller;

import com.aitestpro.backend.common.BusinessException;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Website smoke testing has been removed from the product UI.
 * Endpoint kept only to return a clear message if an old client calls it.
 */
@RestController
@RequestMapping("/api/projects")
public class SmokeTestController {

    @PostMapping("/{id}/smoke-test")
    public void runSmokeTest(@PathVariable Long id) {
        throw new BusinessException(
                "Website smoke testing has been removed. Use Test Runs for manual Pass/Fail results."
        );
    }
}
