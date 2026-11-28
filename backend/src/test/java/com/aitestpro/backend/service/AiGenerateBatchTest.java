package com.aitestpro.backend.service;

import com.aitestpro.backend.config.AiProperties;
import com.aitestpro.backend.dto.ai.AiGenerateResponse;
import com.aitestpro.backend.dto.ai.GeneratedTestCaseDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiGenerateBatchTest {

    private AiGenerationService service;

    @BeforeEach
    void setUp() {
        AiProperties properties = new AiProperties();
        properties.setProvider("builtin");
        service = new AiGenerationService(properties, new ObjectMapper());
    }

    @Test
    void generateTenDraftsForToyCarSearch() {
        AiGenerateResponse first = service.generateBatch(
                "I want to test searching for a toy car on a shopping website.",
                null,
                10
        );
        assertEquals(10, first.getCases().size());
        assertTrue(first.getCases().stream().anyMatch(c -> c.getTitle().toLowerCase().contains("toy car")));
    }

    @Test
    void needMoreAppendsWithoutDuplicateTitles() {
        String situation = "I want to test searching for a toy car on a shopping website.";
        AiGenerateResponse first = service.generateBatch(situation, null, 10);
        List<String> existing = first.getCases().stream().map(GeneratedTestCaseDto::getTitle).toList();
        AiGenerateResponse more = service.generateBatch(situation, existing, 10);
        assertFalse(more.getCases().isEmpty());
        for (GeneratedTestCaseDto draft : more.getCases()) {
            assertFalse(existing.contains(draft.getTitle()), "duplicate title: " + draft.getTitle());
        }
    }

    @Test
    void positiveBatchReturnsTenPositiveDrafts() {
        AiGenerateResponse first = service.generateBatch(
                "I want to test searching for a toy car on a shopping website.",
                null,
                10,
                "POSITIVE"
        );
        assertEquals(10, first.getCases().size());
        assertTrue(first.getCases().stream().allMatch(c -> "POSITIVE".equals(c.getType())));

        List<String> existing = first.getCases().stream().map(GeneratedTestCaseDto::getTitle).toList();
        AiGenerateResponse more = service.generateBatch(
                "I want to test searching for a toy car on a shopping website.",
                existing,
                10,
                "POSITIVE"
        );
        assertFalse(more.getCases().isEmpty());
        assertTrue(more.getCases().stream().allMatch(c -> "POSITIVE".equals(c.getType())));
        for (GeneratedTestCaseDto draft : more.getCases()) {
            assertFalse(existing.contains(draft.getTitle()));
        }
    }

    @Test
    void negativeBatchReturnsTenNegativeDrafts() {
        AiGenerateResponse first = service.generateBatch(
                "I want to test searching for a toy car on a shopping website.",
                null,
                10,
                "NEGATIVE"
        );
        assertEquals(10, first.getCases().size());
        assertTrue(first.getCases().stream().allMatch(c -> "NEGATIVE".equals(c.getType())));

        List<String> existing = first.getCases().stream().map(GeneratedTestCaseDto::getTitle).toList();
        AiGenerateResponse more = service.generateBatch(
                "I want to test searching for a toy car on a shopping website.",
                existing,
                10,
                "NEGATIVE"
        );
        assertFalse(more.getCases().isEmpty());
        assertTrue(more.getCases().stream().allMatch(c -> "NEGATIVE".equals(c.getType())));
    }

    @Test
    void statedCharacterLimitCreatesPositiveAndNegativeBoundaryCases() {
        String situation = "Search box allows a maximum of 50 characters when searching for a toy car.";
        AiGenerateResponse positive = service.generateBatch(situation, null, 10, "POSITIVE");
        AiGenerateResponse negative = service.generateBatch(situation, null, 10, "NEGATIVE");
        assertTrue(positive.getCases().stream()
                .anyMatch(c -> c.getTitle().toLowerCase().contains("exactly 50")));
        assertTrue(negative.getCases().stream()
                .anyMatch(c -> c.getTitle().toLowerCase().contains("51")));
    }

    @Test
    void boundaryBatchReturnsTenBoundaryDrafts() {
        String situation = "I want to test searching for a toy car on a shopping website.";
        AiGenerateResponse first = service.generateBatch(situation, null, 10, "BOUNDARY");
        assertEquals(10, first.getCases().size());
        assertTrue(first.getCases().stream().allMatch(c -> "BOUNDARY".equals(c.getType())));

        List<String> existing = first.getCases().stream().map(GeneratedTestCaseDto::getTitle).toList();
        AiGenerateResponse more = service.generateBatch(situation, existing, 10, "BOUNDARY");
        assertFalse(more.getCases().isEmpty());
        assertTrue(more.getCases().stream().allMatch(c -> "BOUNDARY".equals(c.getType())));
        for (GeneratedTestCaseDto draft : more.getCases()) {
            assertFalse(existing.contains(draft.getTitle()));
        }
    }
}
