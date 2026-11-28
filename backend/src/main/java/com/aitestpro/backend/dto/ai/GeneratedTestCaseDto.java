package com.aitestpro.backend.dto.ai;

public class GeneratedTestCaseDto {

    private final String id;
    private final String type;
    private final String title;
    private final String priority;
    private final String steps;
    private final String expectedResult;

    public GeneratedTestCaseDto(
            String id,
            String type,
            String title,
            String priority,
            String steps,
            String expectedResult
    ) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.priority = priority;
        this.steps = steps;
        this.expectedResult = expectedResult;
    }

    public String getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getPriority() {
        return priority;
    }

    public String getSteps() {
        return steps;
    }

    public String getExpectedResult() {
        return expectedResult;
    }
}
