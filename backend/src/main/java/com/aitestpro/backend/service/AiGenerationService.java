package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.config.AiProperties;
import com.aitestpro.backend.dto.ai.AiAnalyzeResponse;
import com.aitestpro.backend.dto.ai.AiGenerateResponse;
import com.aitestpro.backend.dto.ai.AiGuideResponse;
import com.aitestpro.backend.dto.ai.GeneratedTestCaseDto;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Analyzes requirements and generates typed test cases via the configured AI provider.
 */
@Service
public class AiGenerationService {

    private static final Logger log = LoggerFactory.getLogger(AiGenerationService.class);
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "POSITIVE", "NEGATIVE", "BOUNDARY", "EDGE", "SECURITY"
    );

    private final AiProperties aiProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public AiGenerationService(AiProperties aiProperties, ObjectMapper objectMapper) {
        this.aiProperties = aiProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public AiAnalyzeResponse analyze(String requirementText) {
        String text = requireText(requirementText);
        String provider = resolveProvider();
        if ("builtin".equals(provider)) {
            return new AiAnalyzeResponse(builtinAnalyze(text), "builtin");
        }
        if ("openai".equals(provider)) {
            ensureOpenAiConfigured();
            String prompt = """
                    You are a senior QA analyst. Analyze this software requirement.
                    Return plain text with short sections:
                    1) Summary
                    2) Ambiguities / missing acceptance criteria
                    3) Suggested test scenarios
                    4) Risks
                    Do not invent business rules that are not implied by the text.

                    REQUIREMENT:
                    """ + text;
            String analysis = chatCompletion(
                    "You help software testers analyze requirements clearly and cautiously.",
                    prompt
            );
            return new AiAnalyzeResponse(analysis.trim(), "openai");
        }
        throw new BusinessException("Unknown AI provider '" + provider
                + "'. Set aitestpro.ai.provider to 'openai' or 'builtin'.");
    }

    public AiGenerateResponse generate(String requirementText, List<String> types) {
        String text = requireText(requirementText);
        List<String> selected = normalizeTypes(types);
        String provider = resolveProvider();
        if ("builtin".equals(provider)) {
            return new AiGenerateResponse("builtin", builtinGenerate(text, selected));
        }
        if ("openai".equals(provider)) {
            ensureOpenAiConfigured();
            String typeList = String.join(", ", selected);
            String prompt = """
                    Generate software test cases ONLY for these types: %s.
                    Return STRICT JSON only (no markdown) with shape:
                    {"cases":[{"type":"POSITIVE","title":"...","priority":"HIGH|MEDIUM|LOW","steps":"...","expectedResult":"..."}]}
                    Rules:
                    - Include at least one case per requested type
                    - type must be one of: %s
                    - Titles must describe the SPECIFIC behavior under test (complete sentence). Never use generic fragments like "Reject invalid input for…" or truncate with "…"
                    - Example style: "Show an error when the return date is before the departure date"
                    - steps must be concrete numbered actions based on the requirement
                    - expectedResult must be concrete; if an exact error message is not specified, say "The form displays a validation error" — do not invent message text
                    - Do not invent unrelated features; stay faithful to the requirement

                    REQUIREMENT:
                    %s
                    """.formatted(typeList, typeList, text);
            String raw = chatCompletion(
                    "You generate structured QA test cases. Respond with JSON only.",
                    prompt
            );
            List<GeneratedTestCaseDto> cases = parseGeneratedCases(raw, selected);
            return new AiGenerateResponse("openai", cases);
        }
        throw new BusinessException("Unknown AI provider '" + provider
                + "'. Set aitestpro.ai.provider to 'openai' or 'builtin'.");
    }

    /**
     * Returns up to {@code batchSize} distinct cases, skipping titles in
     * {@code existingTitles}. When {@code caseType} is POSITIVE, NEGATIVE, or BOUNDARY,
     * only that polarity is returned (including stated-limit boundary checks).
     */
    public AiGenerateResponse generateBatch(
            String requirementText,
            List<String> existingTitles,
            int batchSize
    ) {
        return generateBatch(requirementText, existingTitles, batchSize, null);
    }

    public AiGenerateResponse generateBatch(
            String requirementText,
            List<String> existingTitles,
            int batchSize,
            String caseType
    ) {
        String text = requireText(requirementText);
        int size = batchSize <= 0 ? 10 : Math.min(batchSize, 10);
        String polarity = normalizePolarity(caseType);
        Set<String> seen = new HashSet<>();
        if (existingTitles != null) {
            for (String t : existingTitles) {
                if (t != null && !t.isBlank()) {
                    seen.add(fingerprint(t));
                }
            }
        }
        String provider = resolveProvider();
        List<GeneratedTestCaseDto> pool;
        if ("builtin".equals(provider)) {
            pool = polarity == null ? builtinScenarioPool(text) : builtinPolarityPool(text, polarity);
        } else if ("openai".equals(provider)) {
            ensureOpenAiConfigured();
            pool = openaiBatchPool(text, existingTitles, size + seen.size() + 5, polarity);
        } else {
            throw new BusinessException("Unknown AI provider '" + provider
                    + "'. Set aitestpro.ai.provider to 'openai' or 'builtin'.");
        }

        List<GeneratedTestCaseDto> picked = new ArrayList<>();
        for (GeneratedTestCaseDto candidate : pool) {
            if (polarity != null && !polarity.equalsIgnoreCase(candidate.getType())) {
                continue;
            }
            String fp = fingerprint(candidate.getTitle());
            if (seen.contains(fp)) {
                continue;
            }
            seen.add(fp);
            picked.add(candidate);
            if (picked.size() >= size) {
                break;
            }
        }

        int startIndex = existingTitles == null ? 1 : existingTitles.size() + 1;
        List<GeneratedTestCaseDto> numbered = new ArrayList<>();
        for (int i = 0; i < picked.size(); i++) {
            GeneratedTestCaseDto c = picked.get(i);
            numbered.add(new GeneratedTestCaseDto(
                    "AI-" + String.format("%03d", startIndex + i),
                    polarity == null ? c.getType() : polarity,
                    c.getTitle(),
                    c.getPriority(),
                    c.getSteps(),
                    c.getExpectedResult()
            ));
        }

        String label = polarity == null ? "test cases" : polarity.toLowerCase() + " test cases";
        String message = null;
        if (numbered.isEmpty()) {
            message = "No more distinct " + label + " for this situation. "
                    + "Add more detail to the description and try again.";
        } else if (numbered.size() < size) {
            message = "Only " + numbered.size() + " distinct " + label
                    + " available for this situation. "
                    + "Add more detail to the description for additional scenarios.";
        }
        return new AiGenerateResponse(provider, numbered, message);
    }

    private String normalizePolarity(String caseType) {
        if (caseType == null || caseType.isBlank()) {
            return null;
        }
        String value = caseType.trim().toUpperCase(Locale.ROOT);
        if ("POSITIVE".equals(value) || "NEGATIVE".equals(value) || "BOUNDARY".equals(value)) {
            return value;
        }
        throw new BusinessException("caseType must be POSITIVE, NEGATIVE, BOUNDARY, or omitted.");
    }

    /**
     * Taskcase AI Generator: numbered walkthrough + up to 10 distinct cases for the situation.
     */
    public AiGuideResponse generateGuide(String situationText) {
        String text = requireText(situationText);
        String provider = resolveProvider();
        List<GeneratedTestCaseDto> pool;
        String steps;
        if ("builtin".equals(provider)) {
            pool = builtinScenarioPool(text);
            steps = builtinStepsToFollow(text);
        } else if ("openai".equals(provider)) {
            ensureOpenAiConfigured();
            GuideBundle bundle = openaiGuideBundle(text);
            pool = bundle.cases();
            steps = bundle.steps();
        } else {
            throw new BusinessException("Unknown AI provider '" + provider
                    + "'. Set aitestpro.ai.provider to 'openai' or 'builtin'.");
        }

        Set<String> seen = new HashSet<>();
        List<GeneratedTestCaseDto> picked = new ArrayList<>();
        for (GeneratedTestCaseDto candidate : pool) {
            String fp = fingerprint(candidate.getTitle());
            if (seen.contains(fp)) {
                continue;
            }
            seen.add(fp);
            picked.add(candidate);
            if (picked.size() >= 10) {
                break;
            }
        }

        List<GeneratedTestCaseDto> numbered = new ArrayList<>();
        for (int i = 0; i < picked.size(); i++) {
            GeneratedTestCaseDto c = picked.get(i);
            numbered.add(new GeneratedTestCaseDto(
                    "AI-" + String.format("%03d", i + 1),
                    c.getType(),
                    c.getTitle(),
                    c.getPriority(),
                    c.getSteps(),
                    c.getExpectedResult()
            ));
        }

        String message = null;
        if (numbered.isEmpty()) {
            message = "Not enough detail to generate test cases. Describe the screens, fields, and cities or values involved.";
        } else if (numbered.size() < 10) {
            message = "Only " + numbered.size() + " distinct case(s) available for this situation. "
                    + "Add origin/destination cities, dates, or field rules to generate more scenarios.";
        }
        return new AiGuideResponse(provider, steps, numbered, message);
    }

    private record GuideBundle(String steps, List<GeneratedTestCaseDto> cases) {
    }

    private GuideBundle openaiGuideBundle(String text) {
        String prompt = """
                The user described this task:
                %s

                Return STRICT JSON only (no markdown):
                {"stepsToFollow":"1. ...\\n2. ...","cases":[{"type":"POSITIVE|NEGATIVE|BOUNDARY|EDGE|SECURITY","title":"...","priority":"HIGH|MEDIUM|LOW","steps":"...","expectedResult":"..."}]}

                Rules:
                - stepsToFollow: numbered plain-language walkthrough naming screens, fields, and buttons; use example cities when the user only names a country
                - Prefer up to 10 DISTINCT cases in category order Positive, Negative, Boundary, Edge, Security (then more of those types)
                - Titles and steps must be concrete for THIS situation
                - Flag uncertain rules with "[Needs confirmation]"
                - Security: ordinary checks (signed-out user prompted to sign in before bookings)
                """.formatted(text);
        String raw = chatCompletion(
                "You generate QA walkthroughs and test cases. Respond with JSON only.",
                prompt
        );
        String json = extractJson(raw);
        try {
            JsonNode root = objectMapper.readTree(json);
            String steps = root.path("stepsToFollow").asText("").trim();
            if (steps.isBlank()) {
                steps = builtinStepsToFollow(text);
            }
            List<GeneratedTestCaseDto> cases = parseGeneratedCases(raw, List.copyOf(ALLOWED_TYPES));
            return new GuideBundle(steps, cases);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Could not parse AI guide response: " + ex.getMessage());
        }
    }

    private List<GeneratedTestCaseDto> openaiBatchPool(
            String text,
            List<String> existingTitles,
            int want,
            String polarity
    ) {
        String exclude = existingTitles == null || existingTitles.isEmpty()
                ? "(none)"
                : String.join(" | ", existingTitles);
        String typeRule;
        String allowedTypes;
        if ("POSITIVE".equals(polarity)) {
            allowedTypes = "POSITIVE";
            typeRule = """
                    - EVERY case type must be POSITIVE
                    - Each case must use valid input or an expected successful action
                    - If the situation states a numeric/character limit, include the exact-limit boundary as a POSITIVE case (e.g. exactly 50 when max is 50)
                    - Do not invent limits that were not stated
                    """;
        } else if ("NEGATIVE".equals(polarity)) {
            allowedTypes = "NEGATIVE";
            typeRule = """
                    - EVERY case type must be NEGATIVE
                    - Each case must use invalid input or an unsuccessful / blocked action
                    - If the situation states a numeric/character limit, include over-limit as a NEGATIVE case (e.g. 51 when max is 50)
                    - Do not invent limits that were not stated
                    - Do not invent exact error message text
                    """;
        } else if ("BOUNDARY".equals(polarity)) {
            allowedTypes = "BOUNDARY";
            typeRule = """
                    - EVERY case type must be BOUNDARY
                    - Focus on edges of allowed ranges: min, max, exact limit, one below, one above
                    - If the situation states a numeric/character limit, include exactly that limit and one over/under it
                    - Do not invent limits that were not stated; use only natural edges of the described feature otherwise
                    - Do not invent exact error message text
                    """;
        } else {
            allowedTypes = "POSITIVE|NEGATIVE|BOUNDARY|EDGE|SECURITY";
            typeRule = """
                    - Focus ONLY on the feature the user described. Do not invent filters, sorting, exact prices, or exact error messages unless mentioned.
                    - Prefer Positive, Negative, and Boundary cases where they make sense
                    """;
        }
        String prompt = """
                The user described this situation:
                %s

                Generate up to %d DISTINCT software test cases as STRICT JSON only:
                {"cases":[{"type":"%s","title":"...","priority":"HIGH|MEDIUM|LOW","steps":"...","expectedResult":"..."}]}

                Rules:
                %s
                - Titles must be complete, specific sentences (no truncation with "…")
                - Steps must be concrete numbered actions for THIS situation
                - expectedResult must be observable; if an exact message is unknown, say "A validation message is shown" or label "[Assumption: …]" / "[Needs confirmation]"
                - Do not repeat any of these existing titles (or the same idea in different words): %s
                """.formatted(text, want, allowedTypes, typeRule, exclude);
        String raw = chatCompletion(
                "You generate structured QA test cases. Respond with JSON only.",
                prompt
        );
        Set<String> allowed = polarity != null ? Set.of(polarity) : ALLOWED_TYPES;
        return parseGeneratedCases(raw, List.copyOf(allowed));
    }

    /**
     * Dedicated positive, negative, or boundary draft pool (at least 15 ideas when the situation has detail).
     */
    private List<GeneratedTestCaseDto> builtinPolarityPool(String text, String polarity) {
        String cleaned = cleanRequirement(text);
        String lower = cleaned.toLowerCase(Locale.ROOT);
        Integer charLimit = extractStatedCharacterLimit(lower);
        List<GeneratedTestCaseDto> pool = new ArrayList<>();

        if ("POSITIVE".equals(polarity)) {
            if (isProductSearchSituation(lower)) {
                pool.addAll(productSearchPositiveDrafts(extractSearchQuery(cleaned, lower), charLimit));
            } else {
                pool.addAll(genericPositiveDrafts(cleaned, charLimit));
            }
        } else if ("NEGATIVE".equals(polarity)) {
            if (isProductSearchSituation(lower)) {
                pool.addAll(productSearchNegativeDrafts(extractSearchQuery(cleaned, lower), charLimit));
            } else {
                pool.addAll(genericNegativeDrafts(cleaned, charLimit));
            }
        } else if ("BOUNDARY".equals(polarity)) {
            if (isProductSearchSituation(lower)) {
                pool.addAll(productSearchBoundaryDrafts(extractSearchQuery(cleaned, lower), charLimit));
            } else {
                pool.addAll(genericBoundaryDrafts(cleaned, charLimit));
            }
        }
        return pool;
    }

    private Integer extractStatedCharacterLimit(String lower) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?:maximum|max(?:imum)?\\s+of|up\\s+to|no\\s+more\\s+than|limit(?:ed)?\\s+to)\\s+(\\d{1,4})\\s*(?:characters?|chars?|letters?)")
                .matcher(lower);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        m = java.util.regex.Pattern
                .compile("(\\d{1,4})\\s*(?:characters?|chars?)\\s*(?:maximum|max|limit|or\\s+less|or\\s+fewer)")
                .matcher(lower);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        return null;
    }

    private List<GeneratedTestCaseDto> productSearchPositiveDrafts(String query, Integer charLimit) {
        List<GeneratedTestCaseDto> pool = new ArrayList<>();
        pool.add(draft("POSITIVE", "MEDIUM",
                "Search for \"" + query + "\" with a normal valid query",
                "1. Open the shopping website search page\n"
                        + "2. Enter \"" + query + "\" in the search box\n"
                        + "3. Submit the search\n"
                        + "4. Observe the results",
                "Results related to \"" + query + "\" are shown. [Needs confirmation: exact layout.]"));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Open a product from \"" + query + "\" search results",
                "1. Search for \"" + query + "\"\n"
                        + "2. Click one result\n"
                        + "3. Observe the product page",
                "A product detail page opens for the chosen result."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Search for \"" + query + "\" using mixed letter casing",
                "1. Enter \"" + query + "\" with mixed uppercase/lowercase letters\n"
                        + "2. Submit the search",
                "Matching results still appear if search is case-insensitive. [Assumption: case does not block matches.]"));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Search for \"" + query + "\" from an inner catalog page",
                "1. Open a non-home catalog page\n"
                        + "2. Use the header search box\n"
                        + "3. Search for \"" + query + "\"",
                "Search works from the inner page and shows related results."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Confirm result titles relate to \"" + query + "\"",
                "1. Search for \"" + query + "\"\n"
                        + "2. Review titles or snippets on the first results page",
                "At least some visible results relate to the searched term."));
        pool.add(draft("POSITIVE", "LOW",
                "Return to results with browser Back after opening a \"" + query + "\" product",
                "1. Search for \"" + query + "\"\n"
                        + "2. Open one product\n"
                        + "3. Use browser Back",
                "The previous results state returns without an application error."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Search again with a closely related valid query after \"" + query + "\"",
                "1. Complete a search for \"" + query + "\"\n"
                        + "2. Edit the box to a closely related valid term\n"
                        + "3. Submit again",
                "Results update for the new valid query."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Trimmed spaces around \"" + query + "\" still find products",
                "1. Type spaces before and after \"" + query + "\"\n"
                        + "2. Submit the search",
                "Spaces are trimmed or ignored and related results appear."));
        pool.add(draft("POSITIVE", "LOW",
                "Clear and re-enter \"" + query + "\" then search successfully",
                "1. Type part of the query, clear it\n"
                        + "2. Enter the full \"" + query + "\"\n"
                        + "3. Submit",
                "Search completes successfully with related results."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Use Enter key to submit a valid \"" + query + "\" search",
                "1. Focus the search box\n"
                        + "2. Type \"" + query + "\"\n"
                        + "3. Press Enter",
                "Search runs and shows results without requiring a second click."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Search for a short but valid fragment of \"" + query + "\"",
                "1. Enter the first meaningful word of \"" + query + "\"\n"
                        + "2. Submit",
                "The site returns related results or a clear no-match state for that valid short query."));
        pool.add(draft("POSITIVE", "LOW",
                "Complete two successful searches in one session",
                "1. Search for \"" + query + "\"\n"
                        + "2. Search for another valid related product term\n"
                        + "3. Observe both complete",
                "Both searches complete without crashing."));
        if (charLimit != null) {
            pool.add(0, draft("POSITIVE", "HIGH",
                    "Accept search text of exactly " + charLimit + " characters (stated maximum)",
                    "1. Open the search box\n"
                            + "2. Enter a valid query of exactly " + charLimit + " characters\n"
                            + "3. Submit the search",
                    "The exactly-" + charLimit + "-character query is accepted and search proceeds."));
            pool.add(draft("POSITIVE", "MEDIUM",
                    "Accept a shorter-than-maximum query under the " + charLimit + "-character limit",
                    "1. Enter a valid query shorter than " + charLimit + " characters\n"
                            + "2. Submit",
                    "Search proceeds successfully within the stated limit."));
        }
        pool.add(draft("POSITIVE", "MEDIUM",
                "Stay on results page after a successful \"" + query + "\" search",
                "1. Search for \"" + query + "\"\n"
                        + "2. Wait for results to finish loading\n"
                        + "3. Scroll the list if present",
                "Results remain visible and the page stays usable."));
        pool.add(draft("POSITIVE", "LOW",
                "Copy a product name from results of \"" + query + "\" and search it again",
                "1. Search for \"" + query + "\"\n"
                        + "2. Copy a visible product name from results\n"
                        + "3. Paste it into search and submit",
                "Search completes for that valid product name."));
        return pool;
    }

    private List<GeneratedTestCaseDto> productSearchNegativeDrafts(String query, Integer charLimit) {
        List<GeneratedTestCaseDto> pool = new ArrayList<>();
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Block or warn when search is submitted with an empty query",
                """
                        1. Leave the search box empty
                        2. Click Search / press Enter""",
                "Search does not run as a normal product query, or a validation / empty-state message is shown."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Show a no-match state for a nonsense product query",
                """
                        1. Enter a nonsense string unlikely to match catalog items
                        2. Submit the search""",
                "An empty-results or no-matches state is shown. [Needs confirmation: exact wording.]"));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Treat whitespace-only search input as invalid or empty",
                """
                        1. Enter only spaces in the search box
                        2. Submit""",
                "Whitespace-only input is treated like an empty/invalid search."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Handle a failed network condition during \"" + query + "\" search",
                "1. Simulate a failed network condition if available\n"
                        + "2. Try searching for \"" + query + "\"",
                "A recoverable error or retry state is shown instead of a crash."));
        pool.add(draft("NEGATIVE", "LOW",
                "Navigate away before \"" + query + "\" results finish loading",
                "1. Start searching for \"" + query + "\"\n"
                        + "2. Immediately leave the page",
                "The application remains stable with no uncaught error."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Keep the page safe when script-like text is entered in search",
                """
                        1. Enter simple script-like text such as <script>alert(1)</script>
                        2. Submit
                        3. Observe the results page""",
                "Script content is not executed; text is shown safely or ignored."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Show feedback when required search input cannot be processed",
                """
                        1. Enter unsupported control characters if the keyboard allows
                        2. Submit""",
                "A validation message or safe empty/error state is shown. [Needs confirmation.]"));
        pool.add(draft("NEGATIVE", "LOW",
                "Double-submit Search rapidly and avoid a broken duplicate state",
                "1. Type \"" + query + "\"\n"
                        + "2. Click Search twice quickly",
                "The page does not show a broken duplicate-error state."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Search with only punctuation and observe unsuccessful handling",
                """
                        1. Enter only punctuation characters
                        2. Submit""",
                "A no-match, validation, or empty state is shown."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Clear results expectation when query is deleted before submit",
                """
                        1. Type a query
                        2. Delete all characters
                        3. Submit""",
                "Empty submission is blocked or shows an empty/invalid search state."));
        pool.add(draft("NEGATIVE", "LOW",
                "Open a broken/deep-linked search URL with missing query if supported",
                """
                        1. If the site uses a search URL, open one without a query value
                        2. Observe the page""",
                "The page shows a safe empty or prompt state rather than crashing. [Needs confirmation.]"));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Reject continuing when search returns an explicit error banner",
                "1. Force or wait for a search error state if the environment can produce one\n"
                        + "2. Observe messaging and whether results are absent",
                "An error/empty state is visible and normal product results are not falsely shown."));
        if (charLimit != null) {
            pool.add(0, draft("NEGATIVE", "HIGH",
                    "Reject search text of " + (charLimit + 1) + " characters when maximum is " + charLimit,
                    "1. Enter a query of exactly " + (charLimit + 1) + " characters\n"
                            + "2. Submit the search",
                    "The over-limit query is rejected or truncated with clear unsuccessful handling. "
                            + "[Uses only the stated " + charLimit + "-character maximum.]"));
            pool.add(draft("NEGATIVE", "MEDIUM",
                    "Reject a clearly over-long query well above the " + charLimit + "-character maximum",
                    "1. Paste a query much longer than " + charLimit + " characters\n"
                            + "2. Submit",
                    "Over-limit input is not accepted as a normal successful search."));
        }
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Show unsuccessful handling when catalog has no stock matches for a rare term",
                """
                        1. Enter a rare valid-looking term unlikely to exist
                        2. Submit""",
                "A no-matches state is shown rather than unrelated success results."));
        pool.add(draft("NEGATIVE", "LOW",
                "Keep previous error visible until a new valid search succeeds",
                """
                        1. Trigger an empty or invalid search once
                        2. Observe whether the unsuccessful state remains until corrected""",
                "The unsuccessful state remains clear until the user submits a corrected query. [Needs confirmation.]"));
        return pool;
    }

    private List<GeneratedTestCaseDto> productSearchBoundaryDrafts(String query, Integer charLimit) {
        List<GeneratedTestCaseDto> pool = new ArrayList<>();
        if (charLimit != null) {
            pool.add(draft("BOUNDARY", "HIGH",
                    "Search with exactly " + charLimit + " characters (stated maximum)",
                    "1. Enter a query of exactly " + charLimit + " characters\n"
                            + "2. Submit search",
                    "The exactly-" + charLimit + "-character query is accepted or handled at the stated limit."));
            pool.add(draft("BOUNDARY", "HIGH",
                    "Search with " + (charLimit + 1) + " characters (one over the stated maximum)",
                    "1. Enter a query of exactly " + (charLimit + 1) + " characters\n"
                            + "2. Submit search",
                    "One character over the stated maximum is rejected, truncated, or clearly unsuccessful."));
            pool.add(draft("BOUNDARY", "MEDIUM",
                    "Search with " + Math.max(1, charLimit - 1) + " characters (one under the stated maximum)",
                    "1. Enter a query of " + Math.max(1, charLimit - 1) + " characters\n"
                            + "2. Submit search",
                    "A just-under-maximum query is accepted within the stated limit."));
            pool.add(draft("BOUNDARY", "MEDIUM",
                    "Search with 1 character when maximum is " + charLimit,
                    """
                            1. Enter exactly 1 character
                            2. Submit search""",
                    "A 1-character query is accepted or shows a clear minimum/empty-related outcome. [Needs confirmation: minimum length.]"));
            pool.add(draft("BOUNDARY", "MEDIUM",
                    "Search with 0 characters versus the " + charLimit + "-character maximum",
                    """
                            1. Leave the search box empty
                            2. Submit""",
                    "Empty input is handled as a boundary of the allowed range (blocked or empty state)."));
        }
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Search for \"" + query + "\" with the shortest useful fragment",
                "1. Enter only the first letter or first syllable of \"" + query + "\"\n"
                        + "2. Submit",
                "Very short input produces results or a clear no-match/minimum-length outcome."));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Search for \"" + query + "\" with a single extra trailing space",
                "1. Type \"" + query + "\" plus one trailing space\n"
                        + "2. Submit",
                "A single trailing space is trimmed or still matches \"" + query + "\"."));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Search using only the first word of \"" + query + "\"",
                "1. Enter only the first word of \"" + query + "\"\n"
                        + "2. Submit",
                "Partial-term search returns related results or a clear empty state."));
        pool.add(draft("BOUNDARY", "LOW",
                "Paste a very long query related to \"" + query + "\" without inventing a numeric max",
                "1. Paste a long product-related string\n"
                        + "2. Submit",
                "Long input is accepted, truncated, or rejected without crashing. [Needs confirmation if no max was stated.]"));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Toggle between empty box and one-character input before searching",
                """
                        1. Type one character
                        2. Delete it to empty
                        3. Type one character again
                        4. Submit""",
                "The final one-character boundary input is handled consistently."));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Search \"" + query + "\" then immediately search a one-letter query",
                "1. Complete a normal \"" + query + "\" search\n"
                        + "2. Replace with a one-letter query and submit",
                "Switching from a normal query to a minimal query updates results or messaging cleanly."));
        pool.add(draft("BOUNDARY", "LOW",
                "Use the minimum number of result pages after a \"" + query + "\" search",
                "1. Search for \"" + query + "\"\n"
                        + "2. Stay on the first page of results\n"
                        + "3. Observe paging controls if present",
                "First-page / start-of-list boundary remains usable. [Needs confirmation: paging exists.]"));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Search with mixed spaces inside \"" + query + "\"",
                "1. Enter \"" + query + "\" with an extra space between words if multi-word, otherwise a leading space\n"
                        + "2. Submit",
                "Near-normal spacing is treated as a boundary of accepted query formatting."));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Submit \"" + query + "\" with uppercase-only letters",
                "1. Enter \"" + query.toUpperCase(Locale.ROOT) + "\"\n"
                        + "2. Submit",
                "All-caps input is accepted as a casing boundary of valid search text."));
        pool.add(draft("BOUNDARY", "LOW",
                "Clear to empty after loading results for \"" + query + "\" then submit",
                "1. Search for \"" + query + "\"\n"
                        + "2. Clear the box to empty\n"
                        + "3. Submit",
                "Empty submit after a successful search is handled as a lower boundary."));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Search using a two-character fragment of \"" + query + "\"",
                "1. Enter the first two characters of \"" + query + "\"\n"
                        + "2. Submit",
                "A two-character query sits near the short-input boundary and produces a clear outcome."));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Add one extra character to a successful \"" + query + "\" match and search again",
                "1. Search for \"" + query + "\"\n"
                        + "2. Add one extra letter to the query\n"
                        + "3. Submit",
                "A one-character extension of a known match shows updated results or no-match cleanly."));
        pool.add(draft("BOUNDARY", "LOW",
                "Use browser zoom extremes then search for \"" + query + "\"",
                "1. Zoom the page in or out if the browser allows\n"
                        + "2. Search for \"" + query + "\"",
                "Search still works at an unusual display size. [Needs confirmation.]"));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Submit after selecting all text in the box and replacing with one character",
                """
                        1. Type a longer query
                        2. Select all and replace with one character
                        3. Submit""",
                "Replacing down to a one-character query is handled at the short-input boundary."));
        return pool;
    }

    private List<GeneratedTestCaseDto> genericBoundaryDrafts(String cleaned, Integer charLimit) {
        List<GeneratedTestCaseDto> pool = new ArrayList<>();
        if (charLimit != null) {
            pool.add(draft("BOUNDARY", "HIGH",
                    "Enter exactly " + charLimit + " characters (stated maximum)",
                    "1. Enter exactly " + charLimit + " characters in the limited field\n"
                            + "2. Continue / submit",
                    "Exactly " + charLimit + " characters are handled at the stated limit."));
            pool.add(draft("BOUNDARY", "HIGH",
                    "Enter " + (charLimit + 1) + " characters (one over the stated maximum)",
                    "1. Enter " + (charLimit + 1) + " characters\n"
                            + "2. Continue",
                    "One over the stated maximum is rejected or truncated."));
            pool.add(draft("BOUNDARY", "MEDIUM",
                    "Enter " + Math.max(1, charLimit - 1) + " characters (one under the stated maximum)",
                    "1. Enter " + Math.max(1, charLimit - 1) + " characters\n"
                            + "2. Continue",
                    "Just under the maximum is accepted."));
            pool.add(draft("BOUNDARY", "MEDIUM",
                    "Enter 1 character when maximum is " + charLimit,
                    """
                            1. Enter exactly 1 character
                            2. Continue""",
                    "Single-character input is accepted or shows a clear minimum-related outcome."));
            pool.add(draft("BOUNDARY", "MEDIUM",
                    "Enter 0 characters against the " + charLimit + "-character maximum",
                    """
                            1. Leave the limited field empty
                            2. Continue""",
                    "Empty input is handled as the lower boundary of the field."));
        }
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Use the minimum useful valid values for: " + cleaned,
                """
                        1. Enter the smallest valid set of values for the described fields
                        2. Continue""",
                "Minimum valid values complete or show a clear boundary outcome."));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Use the largest reasonable valid values without inventing an unstated max",
                """
                        1. Enter large but plausible valid values for the described fields
                        2. Continue""",
                "Large valid values are accepted or clearly limited. [Do not invent a numeric max.]"));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Leave optional fields empty and fill required fields only",
                """
                        1. Fill required fields with valid values
                        2. Leave optional fields empty
                        3. Continue""",
                "Empty optional fields sit at an allowed boundary of the form."));
        pool.add(draft("BOUNDARY", "LOW",
                "Enter a single space then a valid character in a text field",
                """
                        1. Type a leading space then a valid character
                        2. Continue""",
                "Leading-space boundary input is trimmed or validated clearly."));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Change a value from empty to one character and submit",
                """
                        1. Leave a field empty briefly
                        2. Enter one character
                        3. Submit""",
                "Transition from empty to one character is handled consistently."));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Submit at the first screen of a multi-step flow if applicable",
                """
                        1. Reach the earliest actionable step described
                        2. Submit/continue with minimal valid data""",
                "Start-of-flow boundary still allows progress with minimal valid data. [Needs confirmation.]"));
        pool.add(draft("BOUNDARY", "LOW",
                "Use today’s date or the earliest allowed date if the situation involves dates",
                """
                        1. If dates are involved, choose the earliest/current allowed date described
                        2. Continue""",
                "Earliest/current date boundary is accepted or clearly rejected per stated rules. [Needs confirmation.]"));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Increase a numeric field by one from a known valid value",
                """
                        1. Enter a valid numeric value if the situation has one
                        2. Increase it by one
                        3. Continue""",
                "One-step numeric boundary is handled clearly. [Only if a numeric field exists.]"));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Decrease a numeric field by one from a known valid value",
                """
                        1. Enter a valid numeric value if present
                        2. Decrease it by one
                        3. Continue""",
                "One-step lower numeric boundary is handled clearly. [Only if a numeric field exists.]"));
        pool.add(draft("BOUNDARY", "LOW",
                "Tab to the last field and submit with minimal valid data",
                """
                        1. Tab through fields
                        2. Enter minimal valid data
                        3. Submit from the last field""",
                "End-of-form keyboard boundary still allows a clear submit outcome."));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Paste then delete down to one character before submit",
                """
                        1. Paste longer text
                        2. Delete until one character remains
                        3. Submit""",
                "Reducing input to one character is handled at the short-input boundary."));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Fill every visible field with the shortest valid value",
                """
                        1. For each visible editable field, enter the shortest valid value
                        2. Continue""",
                "All-fields minimum valid set completes or shows a clear boundary message."));
        pool.add(draft("BOUNDARY", "LOW",
                "Refresh on a form filled with minimal valid values then resubmit",
                """
                        1. Enter minimal valid values
                        2. Refresh if allowed
                        3. Re-enter if needed and submit""",
                "Minimal valid data still works after refresh. [Needs confirmation: draft persistence.]"));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Submit immediately after focusing the first required field once",
                """
                        1. Focus the first required field
                        2. Enter one valid value if required
                        3. Attempt continue""",
                "Early-focus / incomplete-to-minimal boundary shows validation or continues only when valid."));
        return pool;
    }

    private List<GeneratedTestCaseDto> genericPositiveDrafts(String cleaned, Integer charLimit) {
        List<GeneratedTestCaseDto> pool = new ArrayList<>();
        pool.add(draft("POSITIVE", "MEDIUM",
                "Complete the happy path with valid input for: " + cleaned,
                """
                        1. Open the screen described in the situation
                        2. Enter valid values
                        3. Continue / submit""",
                "The described successful action completes."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Repeat the happy path after correcting an earlier mistake",
                """
                        1. Enter invalid input once if needed, then correct it
                        2. Enter valid values
                        3. Continue""",
                "The successful path completes after correction."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Use typical required fields only and succeed",
                """
                        1. Fill only the required fields with valid values
                        2. Leave optional fields empty if present
                        3. Continue""",
                "The action succeeds with required fields only. [Assumption: optional fields may be blank.]"));
        pool.add(draft("POSITIVE", "LOW",
                "Navigate away and return, then complete with valid input",
                """
                        1. Open the screen
                        2. Leave and return
                        3. Enter valid values and continue""",
                "The successful action still completes."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Confirm success feedback after a valid action",
                """
                        1. Complete the valid action
                        2. Observe confirmation, results, or next screen""",
                "An observable success state is shown."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Submit using the primary button with valid data",
                """
                        1. Enter valid data
                        2. Click the primary action button""",
                "The successful action runs."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Submit using Enter/Return with valid data if supported",
                """
                        1. Enter valid data
                        2. Press Enter""",
                "The successful action runs. [Needs confirmation: Enter submits.]"));
        pool.add(draft("POSITIVE", "LOW",
                "Complete the flow twice in one session with valid data",
                """
                        1. Complete once successfully
                        2. Repeat with another valid set of values""",
                "Both successful runs complete."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Use commonly accepted formatting for values described in the situation",
                """
                        1. Enter values in a normal accepted format for the fields involved
                        2. Continue""",
                "The application accepts the valid formatting."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Leave optional notes blank and still succeed",
                """
                        1. Fill required fields
                        2. Leave optional text blank
                        3. Continue""",
                "The action succeeds. [Assumption: optional text may be blank.]"));
        pool.add(draft("POSITIVE", "LOW",
                "Tab through fields and submit valid data",
                """
                        1. Move through fields with Tab
                        2. Enter valid values
                        3. Submit""",
                "Keyboard navigation still allows a successful completion."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Verify the next screen after a successful action remains usable",
                """
                        1. Complete the valid action
                        2. Interact briefly with the next screen or results""",
                "The post-success screen stays usable."));
        if (charLimit != null) {
            pool.add(0, draft("POSITIVE", "HIGH",
                    "Accept input of exactly " + charLimit + " characters (stated maximum)",
                    "1. Enter exactly " + charLimit + " characters in the limited field\n"
                            + "2. Continue / submit",
                    "Exactly " + charLimit + " characters are accepted as valid."));
            pool.add(draft("POSITIVE", "MEDIUM",
                    "Accept input shorter than the stated " + charLimit + "-character maximum",
                    "1. Enter fewer than " + charLimit + " characters\n"
                            + "2. Continue",
                    "Shorter valid input is accepted."));
        }
        pool.add(draft("POSITIVE", "MEDIUM",
                "Save or continue with the minimum useful valid dataset",
                """
                        1. Provide the smallest set of valid required values
                        2. Continue""",
                "The successful action completes with minimal valid data."));
        pool.add(draft("POSITIVE", "LOW",
                "Refresh after success and confirm the app remains stable",
                """
                        1. Complete a valid action
                        2. Refresh if the browser allows
                        3. Observe stability""",
                "The application remains stable after the successful flow."));
        return pool;
    }

    private List<GeneratedTestCaseDto> genericNegativeDrafts(String cleaned, Integer charLimit) {
        List<GeneratedTestCaseDto> pool = new ArrayList<>();
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Block continue when a required field is left blank for: " + cleaned,
                """
                        1. Leave a required field blank
                        2. Click continue / submit""",
                "A validation message is shown and the action is blocked."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Block clearly invalid values for the described fields",
                """
                        1. Enter values that violate the stated rules
                        2. Continue""",
                "A validation message is shown and the action does not succeed."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Treat whitespace-only required text as invalid",
                """
                        1. Enter only spaces in a required text field
                        2. Continue""",
                "Whitespace-only input is treated as invalid/blank."));
        pool.add(draft("NEGATIVE", "LOW",
                "Handle a failed network or server error during submit",
                """
                        1. Fill valid-looking data
                        2. Simulate a failed request if available
                        3. Submit""",
                "A recoverable unsuccessful state is shown instead of a crash."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Keep script-like text from executing in free-text fields",
                """
                        1. Enter simple script-like text in a free-text field
                        2. Continue
                        3. Observe displayed content""",
                "Script content is not executed."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Block submit when dependent fields conflict with the stated rule",
                """
                        1. Enter values that conflict according to the situation
                        2. Continue""",
                "The unsuccessful/conflicting combination is blocked with a validation message."));
        pool.add(draft("NEGATIVE", "LOW",
                "Navigate away mid-submit and confirm stability",
                """
                        1. Start submit
                        2. Leave the page immediately""",
                "The application remains stable."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Show unsuccessful handling for unsupported characters if the situation implies text rules",
                """
                        1. Enter unsupported characters if relevant to the field
                        2. Continue""",
                "Invalid characters are rejected or sanitized with an unsuccessful/safe state. [Needs confirmation.]"));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Double-click submit and avoid a broken duplicate error state",
                """
                        1. Enter invalid data
                        2. Click submit twice quickly""",
                "The page does not enter a broken duplicate state."));
        pool.add(draft("NEGATIVE", "LOW",
                "Clear all fields and attempt submit",
                """
                        1. Clear every editable field
                        2. Submit""",
                "The empty form is blocked with validation."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Correct one field but leave another required field invalid",
                """
                        1. Fix one invalid value
                        2. Leave another required field invalid
                        3. Submit""",
                "Submit remains blocked until all required issues are resolved."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Confirm previous validation remains until input is fixed",
                """
                        1. Trigger a validation failure
                        2. Change an unrelated field only
                        3. Observe whether the unsuccessful state remains""",
                "The validation/unsuccessful state remains until the invalid input is corrected. [Needs confirmation.]"));
        if (charLimit != null) {
            pool.add(0, draft("NEGATIVE", "HIGH",
                    "Reject input of " + (charLimit + 1) + " characters when maximum is " + charLimit,
                    "1. Enter exactly " + (charLimit + 1) + " characters in the limited field\n"
                            + "2. Continue / submit",
                    "Input above the stated " + charLimit + "-character maximum is rejected or not accepted as success."));
            pool.add(draft("NEGATIVE", "MEDIUM",
                    "Reject a much longer value above the stated " + charLimit + "-character maximum",
                    "1. Paste text longer than " + charLimit + " characters\n"
                            + "2. Continue",
                    "Over-limit input does not complete as a successful action."));
        }
        pool.add(draft("NEGATIVE", "LOW",
                "Open the flow while signed out if the situation implies an authenticated action",
                """
                        1. Ensure you are signed out
                        2. Attempt the described action""",
                "The unsuccessful path prompts sign-in or blocks the action. [Needs confirmation if auth is required.]"));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Submit with only optional fields filled and required fields empty",
                """
                        1. Fill optional fields only
                        2. Leave required fields empty
                        3. Submit""",
                "Submit is blocked because required fields are missing."));
        return pool;
    }

    private String fingerprint(String title) {
        return title.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String resolveProvider() {
        String p = aiProperties.getProvider() == null ? "" : aiProperties.getProvider().trim().toLowerCase(Locale.ROOT);
        if (p.isBlank()) {
            return "builtin";
        }
        return p;
    }

    private void ensureOpenAiConfigured() {
        String key = aiProperties.getApiKey();
        if (key == null || key.isBlank()) {
            throw new BusinessException(
                    "AI provider 'openai' is not configured. Set environment variable AI_API_KEY "
                            + "(or OPENAI_API_KEY), then restart the backend. "
                            + "Or set AI_PROVIDER=builtin for local generation without an API key."
            );
        }
        if (aiProperties.getBaseUrl() == null || aiProperties.getBaseUrl().isBlank()) {
            throw new BusinessException("aitestpro.ai.base-url is empty. Set AI_BASE_URL or fix application.yml.");
        }
        if (aiProperties.getModel() == null || aiProperties.getModel().isBlank()) {
            throw new BusinessException("aitestpro.ai.model is empty. Set AI_MODEL or fix application.yml.");
        }
    }

    private String chatCompletion(String system, String user) {
        try {
            String base = aiProperties.getBaseUrl().replaceAll("/$", "");
            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", aiProperties.getModel());
            ArrayNode messages = body.putArray("messages");
            messages.addObject().put("role", "system").put("content", system);
            messages.addObject().put("role", "user").put("content", user);
            body.put("temperature", 0.2);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(base + "/chat/completions"))
                    .timeout(Duration.ofSeconds(Math.max(30, aiProperties.getTimeoutSeconds())))
                    .header("Authorization", "Bearer " + aiProperties.getApiKey().trim())
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String detail = truncate(response.body(), 500);
                throw new BusinessException(
                        "AI provider request failed (HTTP " + response.statusCode() + "). "
                                + "Check AI_API_KEY, AI_BASE_URL, and AI_MODEL. Details: " + detail
                );
            }
            JsonNode root = objectMapper.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            if (content.isBlank()) {
                throw new BusinessException("AI provider returned an empty response. Try again or check the model name.");
            }
            return content;
        } catch (BusinessException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BusinessException("AI request interrupted.");
        } catch (Exception ex) {
            log.error("AI chat completion failed: {}", ex.getMessage(), ex);
            throw new BusinessException(
                    "AI provider request failed: " + ex.getMessage()
                            + ". Verify network access and AI settings (AI_API_KEY / AI_BASE_URL / AI_MODEL)."
            );
        }
    }

    private List<GeneratedTestCaseDto> parseGeneratedCases(String raw, List<String> allowed) {
        String json = extractJson(raw);
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode casesNode = root.has("cases") ? root.get("cases") : root;
            if (!casesNode.isArray()) {
                throw new BusinessException("AI returned invalid JSON (expected a cases array).");
            }
            List<GeneratedTestCaseDto> out = new ArrayList<>();
            int i = 1;
            for (JsonNode node : casesNode) {
                String type = node.path("type").asText("").trim().toUpperCase(Locale.ROOT);
                if (!allowed.contains(type)) {
                    continue;
                }
                String title = node.path("title").asText("").trim();
                if (title.isBlank()) {
                    continue;
                }
                String priority = node.path("priority").asText("MEDIUM").trim().toUpperCase(Locale.ROOT);
                if (!Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL").contains(priority)) {
                    priority = "MEDIUM";
                }
                out.add(new GeneratedTestCaseDto(
                        "AI-" + String.format("%03d", i++),
                        type,
                        title,
                        priority,
                        node.path("steps").asText(""),
                        node.path("expectedResult").asText("")
                ));
            }
            if (out.isEmpty()) {
                throw new BusinessException(
                        "AI returned no usable test cases for the selected types. Try again or simplify the requirement text."
                );
            }
            return out;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Could not parse AI response as JSON: " + ex.getMessage());
        }
    }

    private String extractJson(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            int firstNl = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNl > 0 && lastFence > firstNl) {
                trimmed = trimmed.substring(firstNl + 1, lastFence).trim();
            }
        }
        int startObj = trimmed.indexOf('{');
        int startArr = trimmed.indexOf('[');
        int start;
        if (startObj >= 0 && (startArr < 0 || startObj < startArr)) {
            start = startObj;
            return trimmed.substring(start, trimmed.lastIndexOf('}') + 1);
        }
        if (startArr >= 0) {
            return "{\"cases\":" + trimmed.substring(startArr, trimmed.lastIndexOf(']') + 1) + "}";
        }
        return trimmed;
    }

    private String builtinAnalyze(String text) {
        String cleaned = cleanRequirement(text);
        StringBuilder sb = new StringBuilder();
        sb.append("Requirement review\n\n");
        sb.append("Summary:\n- ").append(cleaned).append("\n\n");
        sb.append("Ambiguities / missing acceptance criteria:\n");
        if (cleaned.length() < 80) {
            sb.append("- Requirement text is short — add actors, steps, and expected results.\n");
        } else {
            sb.append("- Confirm exact field names and success criteria.\n");
            if (!cleaned.toLowerCase(Locale.ROOT).contains("error message")
                    && !cleaned.toLowerCase(Locale.ROOT).contains("displays an error")) {
                sb.append("- Exact validation message text is not specified.\n");
            }
        }
        sb.append("\nSuggested checks:\n");
        sb.append("- Valid / happy-path behavior\n");
        sb.append("- Invalid input that should be blocked\n");
        sb.append("- Boundary and unusual but valid usage\n");
        sb.append("- Security misuse of free-text fields if applicable\n");
        return sb.toString();
    }

    private List<GeneratedTestCaseDto> builtinGenerate(String text, List<String> types) {
        Set<String> wanted = new LinkedHashSet<>(types);
        List<GeneratedTestCaseDto> out = new ArrayList<>();
        int i = 1;
        for (GeneratedTestCaseDto c : builtinScenarioPool(text)) {
            if (!wanted.contains(c.getType())) {
                continue;
            }
            // one per type for typed generate
            if (out.stream().anyMatch(x -> x.getType().equals(c.getType()))) {
                continue;
            }
            out.add(caseOf(i++, c.getType(), c.getPriority(), c.getTitle(), c.getSteps(), c.getExpectedResult()));
            if (out.size() >= wanted.size()) {
                break;
            }
        }
        return out;
    }

    /**
     * Ordered pool: Positive → Negative → Boundary → Edge → Security first,
     * then additional situation-specific cases for “Add 5 More”.
     */
    private List<GeneratedTestCaseDto> builtinScenarioPool(String text) {
        String cleaned = cleanRequirement(text);
        String lower = cleaned.toLowerCase(Locale.ROOT);
        List<GeneratedTestCaseDto> pool = new ArrayList<>();

        if (isRoundTripSituation(lower)) {
            TripCities cities = extractTripCities(cleaned, lower);
            String origin = cities.origin();
            String destination = cities.destination();
            String originHint = cities.originExample() ? origin + " (example)" : origin;
            String destHint = cities.destinationExample() ? destination + " (example)" : destination;

            // Batch 1 — one per category
            pool.add(draft("POSITIVE", "MEDIUM",
                    "Complete a round-trip search from " + origin + " to " + destination + " with all required details filled",
                    "1. Open the flight search form\n"
                            + "2. Select Round Trip\n"
                            + "3. Enter Origin: " + originHint + "\n"
                            + "4. Enter Destination: " + destHint + "\n"
                            + "5. Choose a departure date and a return date on or after departure\n"
                            + "6. Click Search\n"
                            + "7. Select an outbound " + origin + " → " + destination + " flight and a return "
                            + destination + " → " + origin + " flight\n"
                            + "8. Review both legs and continue",
                    "Matching round-trip flights are shown and both legs can be selected. [Needs confirmation: exact results layout.]"));
            pool.add(draft("NEGATIVE", "MEDIUM",
                    "Show an error when Round Trip is selected but the return date is left blank",
                    "1. Open the flight search form\n"
                            + "2. Select Round Trip\n"
                            + "3. Enter Origin: " + originHint + " and Destination: " + destHint + "\n"
                            + "4. Enter a departure date\n"
                            + "5. Leave the return date blank\n"
                            + "6. Click Search",
                    "The form displays a validation error for the missing return date and the search is blocked."));
            pool.add(draft("BOUNDARY", "HIGH",
                    "Accept search when return date equals departure date on a round trip",
                    "1. Open the flight search form\n"
                            + "2. Select Round Trip\n"
                            + "3. Enter Origin: " + originHint + " and Destination: " + destHint + "\n"
                            + "4. Set departure date and return date to the same day\n"
                            + "5. Click Search",
                    "Search continues if same-day round trip is allowed; otherwise the form displays a validation error. [Needs confirmation: whether same-day return is allowed.]"));
            pool.add(draft("EDGE", "MEDIUM",
                    "Switch from One Way to Round Trip and complete the return date before searching",
                    "1. Open the flight search form\n"
                            + "2. Start with One Way; enter Origin: " + originHint + ", Destination: " + destHint
                            + ", and a departure date\n"
                            + "3. Switch the trip type to Round Trip\n"
                            + "4. Enter a return date on or after departure\n"
                            + "5. Click Search",
                    "The form keeps the earlier details, requires a return date, and search continues when it is valid."));
            pool.add(draft("SECURITY", "HIGH",
                    "Prompt a signed-out user to sign in before viewing their bookings",
                    """
                            1. Ensure you are signed out
                            2. Open My Bookings (or equivalent)
                            3. Observe the page response""",
                    "The signed-out user is prompted to sign in before bookings are shown."));

            // Batch 2+ — more round-trip scenarios
            pool.add(draft("NEGATIVE", "MEDIUM",
                    "Show an error when Destination is left blank on a round-trip search",
                    "1. Open the flight search form\n"
                            + "2. Select Round Trip\n"
                            + "3. Enter Origin: " + originHint + ", departure date, return date, and passengers\n"
                            + "4. Leave Destination blank\n"
                            + "5. Click Search",
                    "A missing-destination validation error is shown and the search is blocked."));
            pool.add(draft("NEGATIVE", "MEDIUM",
                    "Show an error when the return date is before the departure date",
                    "1. Open the flight search form\n"
                            + "2. Select Round Trip\n"
                            + "3. Enter Origin: " + originHint + " and Destination: " + destHint + "\n"
                            + "4. Enter a valid departure date\n"
                            + "5. Enter a return date that is earlier than the departure date\n"
                            + "6. Click Search",
                    "The form displays a validation error for the return/departure dates and the search is blocked."));
            pool.add(draft("BOUNDARY", "HIGH",
                    "Reject a round-trip search when passenger count is above the allowed maximum",
                    "1. Open the flight search form\n"
                            + "2. Select Round Trip; enter Origin: " + originHint + ", Destination: " + destHint
                            + ", and dates\n"
                            + "3. Set passengers above the maximum allowed\n"
                            + "4. Click Search",
                    "The form displays a validation error for passengers and the search is blocked. [Needs confirmation: exact passenger limit.]"));
            pool.add(draft("EDGE", "MEDIUM",
                    "Swap origin and destination on a round-trip search and search again",
                    "1. Open the flight search form\n"
                            + "2. Select Round Trip; enter Origin: " + originHint + ", Destination: " + destHint
                            + ", and dates\n"
                            + "3. Swap so Origin becomes " + destination + " and Destination becomes " + origin + "\n"
                            + "4. Click Search",
                    "Search runs with the swapped cities and updated results. [Needs confirmation: whether a swap control exists.]"));
            pool.add(draft("POSITIVE", "MEDIUM",
                    "Search a round-trip with the minimum number of passengers",
                    "1. Open the flight search form\n"
                            + "2. Select Round Trip\n"
                            + "3. Enter Origin: " + originHint + ", Destination: " + destHint
                            + ", departure date, and return date\n"
                            + "4. Set passengers to the minimum allowed (usually 1)\n"
                            + "5. Click Search",
                    "Matching flights are shown for the minimum passenger count."));
            return pool;
        }

        // Date-order situation
        if (lower.contains("return date") && (lower.contains("earlier") || lower.contains("before"))
                && lower.contains("departure")) {
            pool.add(draft("POSITIVE", "MEDIUM", titleForPositive(cleaned), stepsForPositive(cleaned), expectedForPositive(cleaned)));
            pool.add(draft("NEGATIVE", "MEDIUM", titleForNegative(cleaned), stepsForNegative(cleaned), expectedForNegative(cleaned)));
            pool.add(draft("BOUNDARY", "HIGH", titleForBoundary(cleaned), stepsForBoundary(cleaned),
                    "Values inside allowed limits are accepted; values outside are rejected and the form displays a validation error."));
            pool.add(draft("EDGE", "MEDIUM",
                    "Change the departure date after setting return date and confirm validation still applies",
                    """
                            1. Open the flight search form
                            2. Enter a return date
                            3. Change departure so return becomes earlier than departure
                            4. Click Search""",
                    "The form displays a validation error and the search is blocked."));
            pool.add(draft("SECURITY", "HIGH",
                    "Prompt a signed-out user to sign in before viewing their bookings",
                    """
                            1. Ensure you are signed out
                            2. Open My Bookings (or equivalent)
                            3. Observe the page response""",
                    "The signed-out user is prompted to sign in before bookings are shown."));
            // extras
            pool.add(draft("NEGATIVE", "MEDIUM",
                    "Show an error when Destination is left blank",
                    """
                            1. Open the flight search form
                            2. Fill in the other required flight details (origin, departure date, and passengers)
                            3. Leave Destination blank
                            4. Click Search""",
                    "A missing-destination validation error is shown and the search is blocked."));
            pool.add(draft("POSITIVE", "MEDIUM",
                    "Accept search when return date is one day after departure",
                    """
                            1. Open the flight search form
                            2. Enter departure date
                            3. Enter return date one day later
                            4. Click Search""",
                    "The search continues with no date validation error."));
            pool.add(draft("BOUNDARY", "HIGH",
                    "Accept search when return date equals departure date",
                    """
                            1. Open the flight search form
                            2. Set return date equal to departure date
                            3. Click Search""",
                    "Search continues if same-day return is allowed; otherwise the form displays a validation error. [Needs confirmation.]"));
            pool.add(draft("EDGE", "MEDIUM", titleForEdge(cleaned), stepsForEdge(cleaned),
                    "The application remains stable and behaves consistently with the requirement."));
            pool.add(draft("NEGATIVE", "MEDIUM",
                    "Show an error when Origin is left blank",
                    """
                            1. Open the flight search form
                            2. Fill in the other required flight details (destination, departure date, and passengers)
                            3. Leave Origin blank
                            4. Click Search""",
                    "A missing-origin validation error is shown and the search is blocked."));
            return pool;
        }

        // Shopping / product search situation (e.g. “search for a toy car”)
        if (isProductSearchSituation(lower)) {
            String query = extractSearchQuery(cleaned, lower);
            pool.addAll(productSearchDrafts(query, lower));
            return pool;
        }

        // Blank-field situation
        String blankField = detectBlankField(lower);
        if (blankField != null) {
            String label = capitalize(blankField);
            pool.add(draft("POSITIVE", "MEDIUM",
                    "Complete the flight search with all required fields filled including " + label,
                    "1. Open the flight search form\n"
                            + "2. Fill in all required flight details including " + label + "\n"
                            + "3. Click Search",
                    "Matching flights are shown with no validation error."));
            pool.add(draft("NEGATIVE", "MEDIUM", titleForNegative(cleaned), stepsForNegative(cleaned), expectedForNegative(cleaned)));
            pool.add(draft("BOUNDARY", "HIGH",
                    "Clear " + label + " after filling it and try Search again",
                    "1. Open the flight search form\n"
                            + "2. Fill all required fields including " + label + "\n"
                            + "3. Clear " + label + "\n"
                            + "4. Click Search",
                    "A missing-" + blankField + " validation error is shown and the search is blocked."));
            pool.add(draft("EDGE", "MEDIUM", titleForEdge(cleaned), stepsForEdge(cleaned),
                    "The application remains stable and behaves consistently with the requirement."));
            pool.add(draft("SECURITY", "HIGH",
                    "Prompt a signed-out user to sign in before viewing their bookings",
                    """
                            1. Ensure you are signed out
                            2. Open My Bookings (or equivalent)
                            3. Observe the page response""",
                    "The signed-out user is prompted to sign in before bookings are shown."));
            // extras for add-more
            pool.add(draft("NEGATIVE", "MEDIUM",
                    "Show an error when the return date is before the departure date",
                    """
                            1. Open the flight search form
                            2. Enter a valid departure date
                            3. Enter a return date that is earlier than the departure date
                            4. Click Search""",
                    "The form displays a validation error for the return/departure dates and the search is blocked."));
            pool.add(draft("NEGATIVE", "MEDIUM",
                    "Show an error when Origin is left blank",
                    """
                            1. Open the flight search form
                            2. Fill in the other required flight details (destination, departure date, and passengers)
                            3. Leave Origin blank
                            4. Click Search""",
                    "A missing-origin validation error is shown and the search is blocked."));
            pool.add(draft("BOUNDARY", "HIGH", titleForBoundary(cleaned), stepsForBoundary(cleaned),
                    "Values inside allowed limits are accepted; values outside are rejected and the form displays a validation error."));
            pool.add(draft("POSITIVE", "MEDIUM", titleForPositive(cleaned), stepsForPositive(cleaned), expectedForPositive(cleaned)));
            pool.add(draft("EDGE", "MEDIUM",
                    "Paste whitespace-only text into " + label + " and click Search",
                    "1. Open the flight search form\n"
                            + "2. Fill other required fields\n"
                            + "3. Enter only spaces in " + label + "\n"
                            + "4. Click Search",
                    "The form treats the field as blank, displays a validation error, and the search is blocked."));
            return pool;
        }

        // Generic situation — still aim for 5+ concrete cases from the text
        pool.add(draft("POSITIVE", "MEDIUM", titleForPositive(cleaned), stepsForPositive(cleaned), expectedForPositive(cleaned)));
        pool.add(draft("NEGATIVE", "MEDIUM", titleForNegative(cleaned), stepsForNegative(cleaned), expectedForNegative(cleaned)));
        pool.add(draft("BOUNDARY", "HIGH", titleForBoundary(cleaned), stepsForBoundary(cleaned),
                "Values inside allowed limits are accepted; values outside are rejected and the form displays a validation error."));
        pool.add(draft("EDGE", "MEDIUM", titleForEdge(cleaned), stepsForEdge(cleaned),
                "The application remains stable and behaves consistently with the requirement."));
        pool.add(draft("SECURITY", "HIGH",
                "Prompt a signed-out user to sign in before viewing their bookings",
                """
                        1. Ensure you are signed out
                        2. Open My Bookings (or equivalent)
                        3. Observe the page response""",
                "The signed-out user is prompted to sign in before bookings are shown."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Show an error when a required field is left blank for: " + cleaned,
                """
                        1. Open the screen described in the situation
                        2. Leave a required field blank
                        3. Click continue / Search""",
                "The form displays a validation error and the action is blocked."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Repeat the happy path after correcting a previous validation error",
                """
                        1. Trigger a validation error once
                        2. Correct the invalid input
                        3. Continue / Search again""",
                "The previous error clears and the happy path completes."));
        pool.add(draft("BOUNDARY", "HIGH",
                "Try the minimum and maximum allowed values for numeric or date fields",
                stepsForBoundary(cleaned),
                "Min/max values behave as allowed; out-of-range values show a validation error."));
        pool.add(draft("EDGE", "MEDIUM",
                "Refresh the page mid-entry and confirm unsaved values are handled safely",
                """
                        1. Enter partial details for the situation
                        2. Refresh the page
                        3. Observe whether data is kept or cleared""",
                "The page reloads without crashing. [Needs confirmation: whether draft values persist.]"));
        pool.add(draft("SECURITY", "MEDIUM",
                "Confirm booking details are not shown to a signed-out user via direct URL",
                """
                        1. While signed out, open a bookings/account URL directly
                        2. Observe the response""",
                "The user is prompted to sign in; booking details are not shown."));
        return pool;
    }

    private boolean isRoundTripSituation(String lower) {
        return lower.contains("round-trip") || lower.contains("round trip") || lower.contains("return flight")
                || (lower.contains("book") && lower.contains("flight") && lower.contains("return"))
                || (lower.contains("from ") && lower.contains(" to ") && lower.contains("flight")
                && (lower.contains("back") || lower.contains("return")));
    }

    private boolean isProductSearchSituation(String lower) {
        boolean mentionsSearch = lower.contains("search") || lower.contains("find") || lower.contains("look up");
        boolean shoppingContext = lower.contains("shop") || lower.contains("store") || lower.contains("product")
                || lower.contains("ecommerce") || lower.contains("e-commerce") || lower.contains("website")
                || lower.contains("toy") || lower.contains("cart") || lower.contains("catalog");
        return mentionsSearch && shoppingContext;
    }

    private String extractSearchQuery(String cleaned, String lower) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?:search(?:ing)?\\s+for|find|look\\s+up)\\s+(?:a\\s+|an\\s+|the\\s+)?([A-Za-z0-9][A-Za-z0-9\\s-]{1,40})",
                        java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(cleaned);
        if (m.find()) {
            String q = m.group(1).trim()
                    .replaceAll("(?i)\\s+on\\s+a\\s+.*$", "")
                    .replaceAll("(?i)\\s+on\\s+the\\s+.*$", "")
                    .replaceAll("(?i)\\s+in\\s+a\\s+.*$", "")
                    .trim();
            if (!q.isBlank()) {
                return q;
            }
        }
        if (lower.contains("toy car")) {
            return "toy car";
        }
        return "the product described";
    }

    private List<GeneratedTestCaseDto> productSearchDrafts(String query, String lower) {
        boolean mentionsFilter = lower.contains("filter") || lower.contains("facet");
        boolean mentionsSort = lower.contains("sort") || lower.contains("order by");
        List<GeneratedTestCaseDto> pool = new ArrayList<>();

        pool.add(draft("POSITIVE", "MEDIUM",
                "Search for \"" + query + "\" and see relevant results",
                "1. Open the shopping website home or search page\n"
                        + "2. Locate the search box\n"
                        + "3. Type \"" + query + "\"\n"
                        + "4. Submit the search (Enter or Search button)\n"
                        + "5. Observe the results list",
                "Results related to \"" + query + "\" are shown. [Needs confirmation: exact ranking and layout.]"));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Show feedback when search is submitted with an empty query",
                """
                        1. Open the shopping website search page
                        2. Leave the search box empty
                        3. Click Search / press Enter""",
                "Search does not run as a normal product query, or a validation / empty-state message is shown. [Needs confirmation: exact empty-search behavior.]"));
        pool.add(draft("BOUNDARY", "HIGH",
                "Search using a very short query related to \"" + query + "\"",
                "1. Open the search box\n"
                        + "2. Enter a short fragment of \"" + query + "\" (for example the first word or first few letters)\n"
                        + "3. Submit the search\n"
                        + "4. Observe results or messaging",
                "The site either returns matching results or shows that no useful matches were found. [Assumption: short queries are allowed.]"));
        pool.add(draft("EDGE", "MEDIUM",
                "Search for \"" + query + "\" with leading and trailing spaces",
                "1. Open the search box\n"
                        + "2. Type spaces before and after \"" + query + "\"\n"
                        + "3. Submit the search",
                "Spaces are ignored or trimmed and results for \"" + query + "\" still appear, or a clear empty/invalid state is shown."));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Search for a nonsense string that should not match real products",
                """
                        1. Open the search box
                        2. Type a nonsense string unlikely to match catalog items
                        3. Submit the search""",
                "An empty-results or no-matches state is shown. [Needs confirmation: exact empty-state wording.]"));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Open a result after searching for \"" + query + "\"",
                "1. Search for \"" + query + "\"\n"
                        + "2. From the results list, open one product\n"
                        + "3. Observe the product detail page",
                "A product detail page opens for the chosen result. [Needs confirmation: required product fields.]"));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Search with mixed letter casing for \"" + query + "\"",
                "1. Open the search box\n"
                        + "2. Enter \"" + query + "\" using mixed or uppercase letters\n"
                        + "3. Submit the search",
                "Results still relate to \"" + query + "\" if search is case-insensitive. [Assumption: case does not block matches.]"));
        pool.add(draft("EDGE", "MEDIUM",
                "Change the search query and search again without leaving the page",
                "1. Search for \"" + query + "\"\n"
                        + "2. Clear or edit the search box\n"
                        + "3. Enter a different related query\n"
                        + "4. Submit again",
                "The results list updates for the new query without crashing."));
        pool.add(draft("NEGATIVE", "LOW",
                "Submit search using only whitespace characters",
                """
                        1. Open the search box
                        2. Enter only spaces
                        3. Submit the search""",
                "Whitespace-only input is treated like an empty search; a validation or empty state is shown."));
        pool.add(draft("POSITIVE", "MEDIUM",
                "Confirm search results include the product name or category for \"" + query + "\"",
                "1. Search for \"" + query + "\"\n"
                        + "2. Scan titles or snippets in the first page of results\n"
                        + "3. Note whether they relate to \"" + query + "\"",
                "At least some visible results relate to the searched term. [Needs confirmation: relevance rules.]"));
        pool.add(draft("EDGE", "MEDIUM",
                "Use browser back after opening a result from a \"" + query + "\" search",
                "1. Search for \"" + query + "\"\n"
                        + "2. Open one result\n"
                        + "3. Use the browser Back control\n"
                        + "4. Observe whether the previous results return",
                "The previous search results (or an equivalent results state) return without an application error."));
        pool.add(draft("BOUNDARY", "MEDIUM",
                "Paste a long query into search and submit",
                "1. Open the search box\n"
                        + "2. Paste a long text string\n"
                        + "3. Submit the search",
                "The site either searches, truncates the query, or shows a validation / empty state without crashing. [Needs confirmation: max length.]"));
        pool.add(draft("POSITIVE", "LOW",
                "Clear the search box after a completed \"" + query + "\" search",
                "1. Complete a search for \"" + query + "\"\n"
                        + "2. Clear the search box\n"
                        + "3. Observe the page",
                "The search box clears. Results may remain until a new search. [Needs confirmation.]"));
        pool.add(draft("SECURITY", "MEDIUM",
                "Enter simple script-like text in search and confirm the page stays safe",
                """
                        1. Open the search box
                        2. Enter simple script-like text such as <script>alert(1)</script>
                        3. Submit the search
                        4. Observe the results page text""",
                "The page does not execute script content; the text is shown safely or ignored. [Ordinary XSS check.]"));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Search while offline or with a blocked network request",
                """
                        1. Open the shopping website
                        2. Simulate a failed network condition if available in your test setup
                        3. Try searching for """ + "\"" + query + "\"",
                "A recoverable error or retry state is shown instead of a crash. [Needs confirmation: offline handling.]"));
        pool.add(draft("EDGE", "LOW",
                "Double-click Search quickly for \"" + query + "\"",
                "1. Type \"" + query + "\"\n"
                        + "2. Click Search twice quickly\n"
                        + "3. Observe results",
                "Results still appear once; the page does not show duplicate broken states."));

        if (mentionsFilter) {
            pool.add(draft("POSITIVE", "MEDIUM",
                    "Apply a filter after searching for \"" + query + "\"",
                    "1. Search for \"" + query + "\"\n"
                            + "2. Apply one filter the page offers\n"
                            + "3. Observe the updated list",
                    "Results update according to the selected filter. [Needs confirmation: available filters.]"));
        }
        if (mentionsSort) {
            pool.add(draft("POSITIVE", "MEDIUM",
                    "Change sort order after searching for \"" + query + "\"",
                    "1. Search for \"" + query + "\"\n"
                            + "2. Change the sort control\n"
                            + "3. Observe the result order",
                    "Result order changes according to the selected sort. [Needs confirmation: sort options.]"));
        }

        // Extra distinct ideas so “Need More?” can append without repeating the first 10 titles.
        pool.add(draft("POSITIVE", "MEDIUM",
                "Search for \"" + query + "\" from the site header on an inner page",
                "1. Navigate to a non-home catalog or content page\n"
                        + "2. Use the header search box\n"
                        + "3. Search for \"" + query + "\"",
                "Search works from the inner page and shows related results."));
        pool.add(draft("BOUNDARY", "LOW",
                "Search for a single character related to \"" + query + "\"",
                "1. Enter only one character in search\n"
                        + "2. Submit\n"
                        + "3. Observe behavior",
                "The site accepts the query, rejects it with a message, or shows broad/empty results. [Needs confirmation: minimum length.]"));
        pool.add(draft("NEGATIVE", "MEDIUM",
                "Cancel or navigate away before search results finish loading",
                "1. Start a search for \"" + query + "\"\n"
                        + "2. Immediately navigate to another page before results finish\n"
                        + "3. Observe stability",
                "The application remains stable with no uncaught error dialog."));
        return pool;
    }

    private record TripCities(String origin, String destination, boolean originExample, boolean destinationExample) {
    }

    /**
     * Pulls origin/destination from phrases like “from Mumbai to Frankfurt”.
     * Country-only mentions (e.g. “Germany”) get a clear city example (Frankfurt).
     */
    private TripCities extractTripCities(String cleaned, String lower) {
        String origin = null;
        String destination = null;
        boolean originExample = false;
        boolean destExample = false;

        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("from\\s+([A-Za-z][A-Za-z\\s-]{1,40}?)\\s+to\\s+([A-Za-z][A-Za-z\\s-]{1,40}?)(?:\\s+and\\s+back|\\s+and\\s+return|\\s*$|[.,])",
                        java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(cleaned);
        if (m.find()) {
            origin = capitalizeWords(m.group(1).trim());
            destination = capitalizeWords(m.group(2).trim()
                    .replaceAll("(?i)\\s+and\\s+back.*$", "")
                    .replaceAll("(?i)\\s+back\\s+to\\s+.*$", "")
                    .trim());
        }

        if (destination == null && (lower.contains("germany") || lower.matches(".*\\bgermany\\b.*"))) {
            destination = "Frankfurt";
            destExample = true;
        }
        if (origin == null && lower.contains("india") && !lower.contains("mumbai")) {
            origin = "Mumbai";
            originExample = true;
        }
        if (origin == null) {
            origin = "Origin city";
            originExample = true;
        }
        if (destination == null) {
            destination = "Destination city";
            destExample = true;
        }
        // Normalize “back to Mumbai” already handled; strip trailing “back…”
        if (destination.toLowerCase(Locale.ROOT).startsWith("back ")) {
            destination = capitalizeWords(destination.substring(5).trim());
        }
        return new TripCities(origin, destination, originExample, destExample);
    }

    private String capitalizeWords(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        String[] parts = value.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isBlank()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(p.charAt(0)));
            if (p.length() > 1) {
                sb.append(p.substring(1));
            }
        }
        return sb.toString();
    }

    private String builtinStepsToFollow(String text) {
        String cleaned = cleanRequirement(text);
        String lower = cleaned.toLowerCase(Locale.ROOT);
        if (isRoundTripSituation(lower)) {
            TripCities cities = extractTripCities(cleaned, lower);
            String origin = cities.origin();
            String destination = cities.destination();
            String originLabel = cities.originExample()
                    ? origin + " (example origin)"
                    : origin;
            String destLabel = cities.destinationExample()
                    ? destination + " (example destination)"
                    : destination;
            return """
                    1. Open the flight search form (Search or Book flights screen)
                    2. Select Round Trip as the trip type
                    3. In the Origin / From field, enter %s
                    4. In the Destination / To field, enter %s
                    5. Choose a departure date
                    6. Choose a return date on or after the departure date
                    7. Set passengers if needed, then click Search
                    8. On the results screen, select an outbound flight (%s → %s)
                    9. Select a return flight (%s → %s)
                    10. Review both flight legs (times, stops, fare) and continue to passenger details or checkout
                    """.formatted(
                    originLabel, destLabel,
                    origin, destination,
                    destination, origin
            ).trim();
        }
        return """
                1. Open the screen that matches the situation you described
                2. Enter the required fields with valid values for that situation
                3. Click the main action (Search, Continue, or Submit)
                4. Review the results or confirmation shown next
                5. Note any validation messages if something is missing or invalid
                """.trim();
    }

    private GeneratedTestCaseDto draft(
            String type, String priority, String title, String steps, String expected
    ) {
        return new GeneratedTestCaseDto(null, type, title, priority, steps, expected);
    }

    private GeneratedTestCaseDto caseOf(
            int index, String type, String priority, String title, String steps, String expected
    ) {
        return new GeneratedTestCaseDto(
                "AI-" + String.format("%03d", index),
                type,
                title,
                priority,
                steps,
                expected
        );
    }

    private String cleanRequirement(String text) {
        return text.replaceAll("\\s+", " ").trim()
                .replaceAll("[\\.]+$", "")
                .trim();
    }

    private String titleForNegative(String cleaned) {
        String lower = cleaned.toLowerCase(Locale.ROOT);
        // "…display an error if the return date is earlier than the departure date"
        if (lower.contains("return date") && (lower.contains("earlier") || lower.contains("before"))
                && lower.contains("departure")) {
            return "Show an error when the return date is before the departure date";
        }
        // "…show an error if I leave the destination blank"
        String blankField = detectBlankField(lower);
        if (blankField != null) {
            return "Show an error when " + capitalize(blankField) + " is left blank";
        }
        if (lower.contains("display an error if ") || lower.contains("show an error if ")
                || lower.contains("displays an error if ") || lower.contains("shows an error if ")) {
            String condition = extractAfter(lower, cleaned,
                    "display an error if ", "displays an error if ",
                    "show an error if ", "shows an error if ");
            if (condition != null) {
                return "Show an error when " + condition;
            }
        }
        if (lower.contains("should ") && lower.contains(" if ")) {
            int ifIdx = lower.indexOf(" if ");
            String condition = cleaned.substring(ifIdx + 4).trim();
            condition = stripLeadingThe(condition);
            if (lower.contains("error")) {
                return "Show an error when " + condition;
            }
            return "Block the action when " + condition;
        }
        return "Show a validation error for invalid input on: " + cleaned;
    }

    private String titleForPositive(String cleaned) {
        String lower = cleaned.toLowerCase(Locale.ROOT);
        if (lower.contains("return date") && lower.contains("departure")) {
            return "Accept the flight search when the return date is on or after the departure date";
        }
        if (lower.startsWith("the ") && lower.contains(" should ")) {
            String rest = cleaned.substring(cleaned.toLowerCase(Locale.ROOT).indexOf(" should ") + 8).trim();
            return capitalize("Verify the application " + rest);
        }
        return "Complete the happy path for: " + cleaned;
    }

    private String titleForBoundary(String cleaned) {
        String lower = cleaned.toLowerCase(Locale.ROOT);
        if (lower.contains("return date") && lower.contains("departure")) {
            return "Accept search when return date equals departure date; reject when return is one day earlier";
        }
        return "Check boundary values described in: " + cleaned;
    }

    private String titleForEdge(String cleaned) {
        return "Handle unusual but valid usage for: " + cleaned;
    }

    private String titleForSecurity(String cleaned) {
        return "Reject malicious input related to: " + cleaned;
    }

    private String stepsForNegative(String cleaned) {
        String lower = cleaned.toLowerCase(Locale.ROOT);
        if (lower.contains("return date") && (lower.contains("earlier") || lower.contains("before"))
                && lower.contains("departure")) {
            return """
                    1. Open the flight search form
                    2. Enter a valid departure date
                    3. Enter a return date that is earlier than the departure date
                    4. Click Search""";
        }
        String blankField = detectBlankField(lower);
        if (blankField != null) {
            String label = capitalize(blankField);
            String others = otherRequiredFlightDetails(blankField);
            return "1. Open the flight search form\n"
                    + "2. Fill in the other required flight details (" + others + ")\n"
                    + "3. Leave " + label + " blank\n"
                    + "4. Click Search";
        }
        // Prefer requirement-specific condition over a generic 3-step template.
        if (lower.contains(" if ")) {
            String condition = cleaned.substring(lower.indexOf(" if ") + 4).trim();
            condition = stripLeadingThe(condition.replaceAll("[\\.]+$", "").trim());
            return "1. Open the screen described in the requirement\n"
                    + "2. Set up the form so that " + condition + "\n"
                    + "3. Click Search / continue";
        }
        return """
                1. Open the screen described in the requirement
                2. Enter input that violates the stated rule
                3. Click Search / continue""";
    }

    private String stepsForPositive(String cleaned) {
        String lower = cleaned.toLowerCase(Locale.ROOT);
        if (lower.contains("return date") && lower.contains("departure")) {
            return """
                    1. Open the flight search form
                    2. Enter a valid departure date
                    3. Enter a return date on or after the departure date
                    4. Search / continue""";
        }
        return """
                1. Open the screen described in the requirement
                2. Enter valid inputs that satisfy the requirement
                3. Continue / submit""";
    }

    private String stepsForBoundary(String cleaned) {
        String lower = cleaned.toLowerCase(Locale.ROOT);
        if (lower.contains("return date") && lower.contains("departure")) {
            return """
                    1. Open the flight search form
                    2. Set return date equal to departure date and search
                    3. Set return date to one day before departure and search""";
        }
        return """
                1. Open the screen described in the requirement
                2. Try the minimum allowed value
                3. Try the maximum allowed value
                4. Try just outside the allowed range""";
    }

    private String stepsForEdge(String cleaned) {
        return """
                1. Open the screen described in the requirement
                2. Use an uncommon but valid combination (optional blanks, refresh, or back navigation)
                3. Observe the result""";
    }

    private String expectedForNegative(String cleaned) {
        String lower = cleaned.toLowerCase(Locale.ROOT);
        String blankField = detectBlankField(lower);
        if (blankField != null) {
            return "A missing-" + blankField + " validation error is shown and the search is blocked.";
        }
        if (lower.contains("return date") && (lower.contains("earlier") || lower.contains("before"))
                && lower.contains("departure")) {
            return "The form displays a validation error for the return/departure dates and the search is blocked.";
        }
        if (lower.contains("error")) {
            return "The form displays a validation error and the search is blocked.";
        }
        return "The form displays a validation error and the search is blocked.";
    }

    /**
     * Detects “leave the destination blank / empty / empty” style conditions.
     * Returns a short field name such as {@code destination} or {@code origin}, or null.
     */
    private String detectBlankField(String lower) {
        // leave the destination blank | leave destination empty | destination is blank
        String[] fields = {"destination", "origin", "departure date", "return date", "from", "to"};
        for (String field : fields) {
            if ((lower.contains("leave") && lower.contains(field)
                    && (lower.contains("blank") || lower.contains("empty")))
                    || (lower.contains(field) && (lower.contains("is blank") || lower.contains("is empty")
                    || lower.contains("left blank") || lower.contains("left empty")))) {
                return field;
            }
        }
        return null;
    }

    private String otherRequiredFlightDetails(String blankField) {
        return switch (blankField) {
            case "destination", "to" -> "origin, departure date, and passengers";
            case "origin", "from" -> "destination, departure date, and passengers";
            case "departure date" -> "origin, destination, and passengers";
            case "return date" -> "origin, destination, departure date, and passengers";
            default -> "the other required flight fields";
        };
    }

    private String expectedForPositive(String cleaned) {
        String lower = cleaned.toLowerCase(Locale.ROOT);
        if (lower.contains("return date") && lower.contains("departure")) {
            return "The flight search continues successfully with no validation error.";
        }
        return "The application completes the described behavior successfully.";
    }

    private String extractAfter(String lower, String original, String... markers) {
        for (String marker : markers) {
            int idx = lower.indexOf(marker);
            if (idx >= 0) {
                String condition = original.substring(idx + marker.length()).trim();
                return stripLeadingThe(condition);
            }
        }
        return null;
    }

    private String stripLeadingThe(String value) {
        String v = value.trim().replaceAll("[\\.]+$", "").trim();
        if (v.toLowerCase(Locale.ROOT).startsWith("the ")) {
            v = v.substring(4);
        }
        return v;
    }

    private String capitalize(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private String requireText(String requirementText) {
        if (requirementText == null || requirementText.isBlank()) {
            throw new BusinessException("Requirement text is required. Type or paste a requirement, or select a saved one.");
        }
        return requirementText.trim();
    }

    private List<String> normalizeTypes(List<String> types) {
        if (types == null || types.isEmpty()) {
            throw new BusinessException("Select at least one test type (Positive, Negative, Boundary, Edge Case, or Security).");
        }
        LinkedHashSet<String> ordered = new LinkedHashSet<>();
        for (String raw : types) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String t = raw.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
            if ("EDGE_CASE".equals(t) || "EDGECASE".equals(t)) {
                t = "EDGE";
            }
            if (!ALLOWED_TYPES.contains(t)) {
                throw new BusinessException("Unsupported test type: " + raw
                        + ". Use POSITIVE, NEGATIVE, BOUNDARY, EDGE, or SECURITY.");
            }
            ordered.add(t);
        }
        if (ordered.isEmpty()) {
            throw new BusinessException("Select at least one test type (Positive, Negative, Boundary, Edge Case, or Security).");
        }
        return List.copyOf(ordered);
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max) + "…";
    }
}
