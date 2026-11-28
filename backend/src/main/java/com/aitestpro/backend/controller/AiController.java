package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.ai.AiAnalyzeRequest;
import com.aitestpro.backend.dto.ai.AiAnalyzeResponse;
import com.aitestpro.backend.dto.ai.AiBatchGenerateRequest;
import com.aitestpro.backend.dto.ai.AiGenerateRequest;
import com.aitestpro.backend.dto.ai.AiGenerateResponse;
import com.aitestpro.backend.dto.ai.AiGuideGenerateRequest;
import com.aitestpro.backend.dto.ai.AiGuideResponse;
import com.aitestpro.backend.service.AiGenerationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiGenerationService aiGenerationService;

    public AiController(AiGenerationService aiGenerationService) {
        this.aiGenerationService = aiGenerationService;
    }

    @PostMapping("/analyze")
    public AiAnalyzeResponse analyze(@Valid @RequestBody AiAnalyzeRequest request) {
        return aiGenerationService.analyze(request.getRequirementText());
    }

    @PostMapping("/generate-test-cases")
    public AiGenerateResponse generate(@Valid @RequestBody AiGenerateRequest request) {
        if (request.getTypes() == null || request.getTypes().isEmpty()) {
            return aiGenerationService.generateBatch(request.getRequirementText(), null, 5);
        }
        return aiGenerationService.generate(request.getRequirementText(), request.getTypes());
    }

    /** First batch or “Need More?” — up to 10 drafts, skips duplicate titles. */
    @PostMapping("/generate-batch")
    public AiGenerateResponse generateBatch(@Valid @RequestBody AiBatchGenerateRequest request) {
        return aiGenerationService.generateBatch(
                request.getRequirementText(),
                request.getExistingTitles(),
                request.getBatchSize() <= 0 ? 10 : request.getBatchSize(),
                request.getCaseType()
        );
    }

    /** Taskcase AI Generator — walkthrough steps + up to 10 related test cases. */
    @PostMapping("/generate-guide")
    public AiGuideResponse generateGuide(@Valid @RequestBody AiGuideGenerateRequest request) {
        return aiGenerationService.generateGuide(request.getSituationText());
    }
}
