package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.testcase.TestCaseRequest;
import com.aitestpro.backend.dto.testcase.TestCaseResponse;
import com.aitestpro.backend.service.TestCaseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/test-cases")
public class TestCaseController {

    private final TestCaseService testCaseService;

    public TestCaseController(TestCaseService testCaseService) {
        this.testCaseService = testCaseService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TestCaseResponse create(@Valid @RequestBody TestCaseRequest request) {
        return testCaseService.create(request);
    }

    @GetMapping
    public List<TestCaseResponse> list(@RequestParam Long projectId) {
        return testCaseService.listByProject(projectId);
    }

    @GetMapping("/{id}")
    public TestCaseResponse get(@PathVariable Long id) {
        return testCaseService.get(id);
    }

    @PutMapping("/{id}")
    public TestCaseResponse update(@PathVariable Long id, @Valid @RequestBody TestCaseRequest request) {
        return testCaseService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        testCaseService.delete(id);
    }
}
