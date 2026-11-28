package com.aitestpro.backend.controller;

import com.aitestpro.backend.common.BusinessException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Historical smoke-run lookup disabled after website smoke testing was removed.
 */
@RestController
@RequestMapping("/api/smoke-runs")
public class SmokeRunController {

    @GetMapping("/{runId}")
    public void getRun(@PathVariable Long runId) {
        throw new BusinessException(
                "Website smoke testing has been removed. Open Test Runs for manual results and PDF reports."
        );
    }
}
