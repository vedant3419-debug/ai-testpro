package com.aitestpro.backend.dto.ai;

import java.util.List;

public class AiGenerateResponse {

    private final String provider;
    private final List<GeneratedTestCaseDto> cases;
    /** Optional note when fewer than requested cases were available. */
    private final String message;

    public AiGenerateResponse(String provider, List<GeneratedTestCaseDto> cases) {
        this(provider, cases, null);
    }

    public AiGenerateResponse(String provider, List<GeneratedTestCaseDto> cases, String message) {
        this.provider = provider;
        this.cases = cases;
        this.message = message;
    }

    public String getProvider() {
        return provider;
    }

    public List<GeneratedTestCaseDto> getCases() {
        return cases;
    }

    public String getMessage() {
        return message;
    }
}
