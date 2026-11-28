package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.testrun.CreateTestRunRequest;
import com.aitestpro.backend.dto.testrun.RecordResultRequest;
import com.aitestpro.backend.dto.testrun.RunCoverageSummary;
import com.aitestpro.backend.dto.testrun.TestRunResponse;
import com.aitestpro.backend.dto.testrun.TestRunResultResponse;
import com.aitestpro.backend.service.TestRunService;
import com.aitestpro.backend.service.report.RunReportDocument;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/test-runs")
public class TestRunController {

    private final TestRunService testRunService;

    public TestRunController(TestRunService testRunService) {
        this.testRunService = testRunService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TestRunResponse create(@Valid @RequestBody CreateTestRunRequest request) {
        return testRunService.create(request);
    }

    @GetMapping
    public List<TestRunResponse> list(@RequestParam(required = false) Long projectId) {
        if (projectId == null) {
            return testRunService.listMine();
        }
        return testRunService.listByProject(projectId);
    }

    @GetMapping("/{id}")
    public TestRunResponse get(@PathVariable Long id) {
        return testRunService.getDetailed(id);
    }

    @PostMapping("/{id}/complete")
    public TestRunResponse complete(@PathVariable Long id) {
        return testRunService.complete(id);
    }

    @PostMapping("/{id}/cases/{testCaseId}")
    public TestRunResponse addCase(@PathVariable Long id, @PathVariable Long testCaseId) {
        return testRunService.addCaseToRun(id, testCaseId);
    }

    @PostMapping("/results/{resultId}")
    public TestRunResultResponse recordResult(
            @PathVariable Long resultId,
            @Valid @RequestBody RecordResultRequest request
    ) {
        return testRunService.recordResult(resultId, request);
    }

    @GetMapping("/{id}/report")
    public RunReportDocument report(@PathVariable Long id) {
        return testRunService.buildReport(id);
    }

    @GetMapping("/{id}/coverage")
    public RunCoverageSummary coverage(@PathVariable Long id) {
        return testRunService.coverage(id);
    }
}
