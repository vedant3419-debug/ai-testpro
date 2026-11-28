package com.aitestpro.backend.dto.ai;

import java.util.List;

public class AiGuideResponse {

    private final String provider;
    /** Numbered walkthrough for completing the task. */
    private final String stepsToFollow;
    private final List<GeneratedTestCaseDto> cases;
    private final String message;

    public AiGuideResponse(
            String provider,
            String stepsToFollow,
            List<GeneratedTestCaseDto> cases,
            String message
    ) {
        this.provider = provider;
        this.stepsToFollow = stepsToFollow;
        this.cases = cases;
        this.message = message;
    }

    public String getProvider() {
        return provider;
    }

    public String getStepsToFollow() {
        return stepsToFollow;
    }

    public List<GeneratedTestCaseDto> getCases() {
        return cases;
    }

    public String getMessage() {
        return message;
    }
}
