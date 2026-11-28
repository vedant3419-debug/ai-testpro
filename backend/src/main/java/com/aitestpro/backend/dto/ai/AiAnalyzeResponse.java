package com.aitestpro.backend.dto.ai;

public class AiAnalyzeResponse {

    private final String analysis;
    private final String provider;

    public AiAnalyzeResponse(String analysis, String provider) {
        this.analysis = analysis;
        this.provider = provider;
    }

    public String getAnalysis() {
        return analysis;
    }

    public String getProvider() {
        return provider;
    }
}
