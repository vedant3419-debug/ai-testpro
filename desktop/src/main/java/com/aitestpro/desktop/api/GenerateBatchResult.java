package com.aitestpro.desktop.api;

import java.util.ArrayList;
import java.util.List;

public class GenerateBatchResult {

    private String provider;
    private String message;
    private List<GeneratedTestCaseDto> cases = new ArrayList<>();

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<GeneratedTestCaseDto> getCases() {
        return cases;
    }

    public void setCases(List<GeneratedTestCaseDto> cases) {
        this.cases = cases;
    }
}
