package com.aitestpro.backend.dto.project;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression: long HTTPS URLs with query/tracking params must pass Bean Validation.
 */
class ProjectRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void createAllowsLongHttpsUrlWithTrackingParams() {
        String longUrl = "https://www.qatarairways.com/en-in/homepage.html"
                + "?gad_source=1&gad_campaignid=2233445566&gclid="
                + "A".repeat(1800);

        CreateProjectRequest request = new CreateProjectRequest();
        request.setName("qutar");
        request.setDescription("");
        request.setWebsiteUrl(longUrl);
        request.setCreatedByUserId(1L);

        Set<ConstraintViolation<CreateProjectRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty(), () -> "Unexpected violations: " + violations);
        assertTrue(longUrl.length() > 500);
        assertTrue(longUrl.length() <= 2048);
    }

    @Test
    void createAllowsEmptyDescription() {
        CreateProjectRequest request = new CreateProjectRequest();
        request.setName("qutar-empty-desc");
        request.setDescription("");
        request.setWebsiteUrl("https://www.qatarairways.com/");
        request.setCreatedByUserId(1L);

        Set<ConstraintViolation<CreateProjectRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty(), () -> "Unexpected violations: " + violations);
    }

    @Test
    void createRejectsUrlLongerThan2048() {
        CreateProjectRequest request = new CreateProjectRequest();
        request.setName("too-long-url");
        request.setDescription("");
        request.setWebsiteUrl("https://www.qatarairways.com/" + "x".repeat(2100));
        request.setCreatedByUserId(1L);

        Set<ConstraintViolation<CreateProjectRequest>> violations = validator.validate(request);
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> "websiteUrl".equals(v.getPropertyPath().toString())));
    }

    @Test
    void updateAllowsLongHttpsUrlWithTrackingParams() {
        String longUrl = "https://www.qatarairways.com/en-gb/?gad_source=1&gad_campaignid=99&utm_term="
                + "B".repeat(1600);

        UpdateProjectRequest request = new UpdateProjectRequest();
        request.setName("qutar");
        request.setDescription(null);
        request.setProjectType(com.aitestpro.backend.domain.enums.ProjectType.WEBSITE);
        request.setWebsiteUrl(longUrl);

        Set<ConstraintViolation<UpdateProjectRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty(), () -> "Unexpected violations: " + violations);
    }
}
