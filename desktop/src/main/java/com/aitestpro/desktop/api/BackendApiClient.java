package com.aitestpro.desktop.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * HTTP client used by the Swing UI to talk to the Spring Boot backend.
 * Call from background threads only (never the Swing EDT).
 */
public class BackendApiClient {

    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public BackendApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public HealthCheckResult checkHealth() {
        try {
            HttpResponse<String> response = send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(baseUrl + "/api/health"))
                            .timeout(Duration.ofSeconds(8))
                            .GET()
                            .header("Accept", "application/json")
                            .build()
            );
            String body = response.body();
            JsonNode json = objectMapper.readTree(body);

            String statusText = textOrDefault(json, "status", "UNKNOWN");
            String application = textOrDefault(json, "application", "unknown");
            String database = textOrDefault(json, "database", "unknown");

            BackendStatus status = switch (statusText) {
                case "UP" -> BackendStatus.UP;
                case "DEGRADED" -> BackendStatus.DEGRADED;
                default -> BackendStatus.UNKNOWN;
            };

            String message = status.getDescription()
                    + " | HTTP " + response.statusCode()
                    + " | DB: " + database;

            return new HealthCheckResult(status, application, database, message, body);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return HealthCheckResult.unreachable("Health check interrupted: " + ex.getMessage());
        } catch (Exception ex) {
            return HealthCheckResult.unreachable(
                    "Cannot reach backend at " + baseUrl + " — " + ex.getMessage()
            );
        }
    }

    public List<UserDto> listUsers() throws ApiException {
        JsonNode root = getJson("/api/users");
        List<UserDto> users = new ArrayList<>();
        for (JsonNode node : asArray(root)) {
            UserDto user = new UserDto();
            user.setId(node.path("id").asLong());
            user.setUsername(node.path("username").asText());
            user.setFullName(node.path("fullName").asText());
            user.setRole(node.path("role").asText());
            users.add(user);
        }
        return users;
    }

    public List<ProjectDto> listProjects() throws ApiException {
        JsonNode root = getJson("/api/projects");
        List<ProjectDto> projects = new ArrayList<>();
        for (JsonNode node : asArray(root)) {
            projects.add(mapProject(node));
        }
        for (ProjectDto project : projects) {
            project.setMemberCount(countArray(getJson("/api/projects/" + project.getId() + "/members")));
            project.setRequirementCount(countArray(getJson("/api/requirements?projectId=" + project.getId())));
        }
        return projects;
    }

    public ProjectDto createProject(String name, String description, String websiteUrl, long createdByUserId)
            throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("name", name);
        body.put("description", description == null ? "" : description);
        if (websiteUrl == null || websiteUrl.isBlank()) {
            body.putNull("websiteUrl");
        } else {
            body.put("websiteUrl", websiteUrl);
        }
        body.put("createdByUserId", createdByUserId);
        JsonNode response = sendJson("POST", "/api/projects", body.toString(), 201);
        return mapProject(response);
    }

    public ProjectDto updateProject(long id, String name, String description, String websiteUrl) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("name", name);
        body.put("description", description == null ? "" : description);
        if (websiteUrl == null || websiteUrl.isBlank()) {
            body.putNull("websiteUrl");
        } else {
            body.put("websiteUrl", websiteUrl);
        }
        JsonNode response = sendJson("PUT", "/api/projects/" + id, body.toString(), 200);
        return mapProject(response);
    }

    public ProjectDto archiveProject(long id) throws ApiException {
        JsonNode response = sendJson("POST", "/api/projects/" + id + "/archive", "", 200);
        return mapProject(response);
    }

    public ProjectDto softDeleteProject(long id, long deletedByUserId) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("deletedByUserId", deletedByUserId);
        JsonNode response = sendJson("DELETE", "/api/projects/" + id, body.toString(), 200);
        return mapProject(response);
    }

    /** @deprecated use softDeleteProject */
    @Deprecated
    public void deleteProject(long id) throws ApiException {
        softDeleteProject(id, 1L);
    }

    public List<ProjectDto> listDeletedProjects() throws ApiException {
        JsonNode root = getJson("/api/projects/deleted");
        List<ProjectDto> projects = new ArrayList<>();
        for (JsonNode node : asArray(root)) {
            projects.add(mapProject(node));
        }
        return projects;
    }

    public ProjectDto restoreProject(long id) throws ApiException {
        JsonNode response = sendJson("POST", "/api/projects/" + id + "/restore", "", 200);
        return mapProject(response);
    }

    public void permanentDeleteProject(long id, long confirmedByUserId, String confirmName, boolean confirmCascade)
            throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("confirmedByUserId", confirmedByUserId);
        body.put("confirmName", confirmName);
        body.put("confirmCascade", confirmCascade);
        sendJson("DELETE", "/api/projects/" + id + "/permanent", body.toString(), 204);
    }

    public JsonNode verifyProjectInMysql(long id) throws ApiException {
        return getJson("/api/projects/" + id + "/verify");
    }

    public JsonNode getProjectRelatedCounts(long id) throws ApiException {
        return getJson("/api/projects/" + id + "/related-counts");
    }

    public JsonNode getDatabaseVerification() throws ApiException {
        return getJson("/api/data-management/verification");
    }

    public JsonNode listDataOperations() throws ApiException {
        return getJson("/api/data-management/operations");
    }

    public SmokeTestResultDto runSmokeTest(long projectId) throws ApiException {
        // Selenium smoke pack can take a while (open + soft checks)
        JsonNode response = sendJson("POST", "/api/projects/" + projectId + "/smoke-test", "", 200, Duration.ofSeconds(180));
        return mapSmokeResult(response);
    }

    public SmokeTestResultDto getSmokeRun(long runId) throws ApiException {
        return mapSmokeResult(getJson("/api/smoke-runs/" + runId));
    }

    private SmokeTestResultDto mapSmokeResult(JsonNode response) {
        SmokeTestResultDto result = new SmokeTestResultDto();
        result.setRunId(response.hasNonNull("runId") ? response.get("runId").asLong() : null);
        result.setProjectId(response.path("projectId").asLong());
        result.setProjectName(response.path("projectName").asText());
        result.setWebsiteUrl(response.path("websiteUrl").asText());
        result.setStatus(response.path("status").asText());
        result.setDurationMs(response.path("durationMs").asLong());
        result.setScreenshotPath(response.hasNonNull("screenshotPath") ? response.get("screenshotPath").asText() : null);
        result.setMessage(response.path("message").asText());
        result.setExecutedAt(response.path("executedAt").asText(""));
        result.setTotalTests(response.path("totalTests").asInt(0));
        result.setPassedCount(response.path("passedCount").asInt(0));
        result.setFailedCount(response.path("failedCount").asInt(0));
        result.setSkippedCount(response.path("skippedCount").asInt(0));
        result.setBlockedCount(response.path("blockedCount").asInt(0));

        List<SmokeTestResultDto.Case> cases = new ArrayList<>();
        for (JsonNode caseNode : asArray(response.path("cases"))) {
            SmokeTestResultDto.Case c = new SmokeTestResultDto.Case();
            c.setTestId(caseNode.path("testId").asText());
            c.setScenario(caseNode.path("scenario").asText());
            c.setExpectedResult(caseNode.path("expectedResult").asText(""));
            c.setActualResult(caseNode.path("actualResult").asText(""));
            c.setStatus(caseNode.path("status").asText());
            c.setDurationMs(caseNode.path("durationMs").asLong());
            c.setErrorMessage(caseNode.hasNonNull("errorMessage") ? caseNode.get("errorMessage").asText() : null);
            c.setSortOrder(caseNode.path("sortOrder").asInt(0));
            cases.add(c);
        }
        result.setCases(cases);

        List<SmokeTestResultDto.Step> steps = new ArrayList<>();
        for (JsonNode stepNode : asArray(response.path("steps"))) {
            SmokeTestResultDto.Step step = new SmokeTestResultDto.Step();
            step.setAction(stepNode.path("action").asText());
            step.setDescription(stepNode.path("description").asText());
            step.setStatus(stepNode.path("status").asText());
            step.setDetail(stepNode.path("detail").asText(""));
            step.setDurationMs(stepNode.path("durationMs").asLong());
            steps.add(step);
        }
        result.setSteps(steps);
        return result;
    }

    public List<TestingSessionDto> listTestingSessions() throws ApiException {
        JsonNode root = getJson("/api/testing-sessions");
        List<TestingSessionDto> sessions = new ArrayList<>();
        for (JsonNode node : asArray(root)) {
            sessions.add(mapTestingSession(node));
        }
        return sessions;
    }

    public TestingSessionDto createTestingSession(
            long projectId,
            String name,
            String websiteUrl,
            String startPage,
            String browser,
            String instructions,
            String authorizedScope,
            long createdByUserId
    ) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("projectId", projectId);
        body.put("name", name);
        body.put("applicationType", "WEBSITE");
        body.put("websiteUrl", websiteUrl);
        if (startPage == null || startPage.isBlank()) {
            body.putNull("startPage");
        } else {
            body.put("startPage", startPage);
        }
        body.put("browser", browser);
        body.put("instructions", instructions);
        body.put("authorizedScope", authorizedScope);
        body.put("createdByUserId", createdByUserId);
        JsonNode response = sendJson("POST", "/api/testing-sessions", body.toString(), 201);
        return mapTestingSession(response);
    }

    public TestingSessionDto updateTestingSession(
            long id,
            String name,
            String websiteUrl,
            String startPage,
            String browser,
            String instructions,
            String authorizedScope
    ) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("name", name);
        body.put("websiteUrl", websiteUrl);
        if (startPage == null || startPage.isBlank()) {
            body.putNull("startPage");
        } else {
            body.put("startPage", startPage);
        }
        body.put("browser", browser);
        body.put("instructions", instructions);
        body.put("authorizedScope", authorizedScope);
        JsonNode response = sendJson("PUT", "/api/testing-sessions/" + id, body.toString(), 200);
        return mapTestingSession(response);
    }

    public TestingSessionDto markSessionReadyForPlan(long id) throws ApiException {
        JsonNode response = sendJson("POST", "/api/testing-sessions/" + id + "/ready-for-plan", "", 200);
        return mapTestingSession(response);
    }

    public TestingSessionDto cancelTestingSession(long id) throws ApiException {
        JsonNode response = sendJson("POST", "/api/testing-sessions/" + id + "/cancel", "", 200);
        return mapTestingSession(response);
    }

    public void deleteTestingSession(long id) throws ApiException {
        sendJson("DELETE", "/api/testing-sessions/" + id, null, 204);
    }

    private TestingSessionDto mapTestingSession(JsonNode node) {
        TestingSessionDto session = new TestingSessionDto();
        session.setId(node.path("id").asLong());
        session.setProjectId(node.path("projectId").asLong());
        session.setProjectName(node.path("projectName").asText(""));
        session.setName(node.path("name").asText());
        session.setApplicationType(node.path("applicationType").asText());
        session.setStatus(node.path("status").asText());
        session.setWebsiteUrl(node.path("websiteUrl").asText());
        session.setStartPage(node.hasNonNull("startPage") ? node.get("startPage").asText() : null);
        session.setEffectiveStartUrl(node.path("effectiveStartUrl").asText(""));
        session.setBrowser(node.path("browser").asText());
        session.setInstructions(node.path("instructions").asText(""));
        session.setAuthorizedScope(node.path("authorizedScope").asText(""));
        session.setCreatedByUserId(node.path("createdByUserId").asLong());
        session.setCreatedByUsername(node.path("createdByUsername").asText(""));
        session.setCreatedAt(node.path("createdAt").asText(""));
        session.setUpdatedAt(node.path("updatedAt").asText(""));
        return session;
    }

    private ProjectDto mapProject(JsonNode node) {
        ProjectDto project = new ProjectDto();
        project.setId(node.path("id").asLong());
        project.setName(node.path("name").asText());
        project.setDescription(node.path("description").asText(""));
        project.setWebsiteUrl(node.hasNonNull("websiteUrl") ? node.get("websiteUrl").asText() : null);
        project.setStatus(node.path("status").asText());
        project.setCreatedByUserId(node.path("createdByUserId").asLong());
        project.setCreatedByUsername(node.path("createdByUsername").asText(""));
        project.setCreatedAt(node.path("createdAt").asText(""));
        project.setUpdatedAt(node.path("updatedAt").asText(""));
        project.setDeleted(node.path("deleted").asBoolean(false));
        project.setDeletedAt(node.hasNonNull("deletedAt") ? node.get("deletedAt").asText() : null);
        project.setDeletedByUsername(node.path("deletedByUsername").asText(""));
        return project;
    }

    private JsonNode getJson(String path) throws ApiException {
        try {
            HttpResponse<String> response = send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(baseUrl + path))
                            .timeout(Duration.ofSeconds(10))
                            .GET()
                            .header("Accept", "application/json")
                            .build()
            );
            ensureSuccess(response, 200);
            return objectMapper.readTree(response.body());
        } catch (ApiException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException("Request interrupted: " + ex.getMessage());
        } catch (Exception ex) {
            throw new ApiException("Request failed: " + ex.getMessage());
        }
    }

    private JsonNode sendJson(String method, String path, String jsonBody, int expectedStatus) throws ApiException {
        return sendJson(method, path, jsonBody, expectedStatus, Duration.ofSeconds(10));
    }

    private JsonNode sendJson(
            String method,
            String path,
            String jsonBody,
            int expectedStatus,
            Duration timeout
    ) throws ApiException {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(timeout)
                    .header("Accept", "application/json");

            if ("POST".equals(method)) {
                if (jsonBody == null || jsonBody.isBlank()) {
                    builder.POST(HttpRequest.BodyPublishers.noBody());
                } else {
                    builder.header("Content-Type", "application/json");
                    builder.POST(HttpRequest.BodyPublishers.ofString(jsonBody));
                }
            } else if ("PUT".equals(method)) {
                builder.header("Content-Type", "application/json");
                builder.PUT(HttpRequest.BodyPublishers.ofString(jsonBody == null ? "{}" : jsonBody));
            } else if ("DELETE".equals(method)) {
                if (jsonBody == null || jsonBody.isBlank()) {
                    builder.DELETE();
                } else {
                    builder.header("Content-Type", "application/json");
                    builder.method("DELETE", HttpRequest.BodyPublishers.ofString(jsonBody));
                }
            } else {
                throw new ApiException("Unsupported method: " + method);
            }

            HttpResponse<String> response = send(builder.build());
            ensureSuccess(response, expectedStatus);
            if (expectedStatus == 204 || response.body() == null || response.body().isBlank()) {
                return objectMapper.createObjectNode();
            }
            return objectMapper.readTree(response.body());
        } catch (ApiException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException("Request interrupted: " + ex.getMessage());
        } catch (Exception ex) {
            throw new ApiException("Request failed: " + ex.getMessage());
        }
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private void ensureSuccess(HttpResponse<String> response, int expectedStatus) throws ApiException {
        if (response.statusCode() == expectedStatus) {
            return;
        }
        String details = response.body();
        try {
            JsonNode error = objectMapper.readTree(details);
            String message = error.path("message").asText("");
            StringBuilder sb = new StringBuilder();
            if (!message.isBlank()) {
                sb.append(message);
            }
            JsonNode detailNode = error.get("details");
            if (detailNode != null && detailNode.isArray() && !detailNode.isEmpty()) {
                if (!sb.isEmpty()) {
                    sb.append('\n');
                }
                for (JsonNode item : detailNode) {
                    sb.append("• ").append(item.asText()).append('\n');
                }
            }
            if (!sb.isEmpty()) {
                details = sb.toString().trim();
            }
        } catch (Exception ignored) {
            // keep raw body
        }
        throw new ApiException("HTTP " + response.statusCode() + ": " + details, response.statusCode());
    }

    private Iterable<JsonNode> asArray(JsonNode root) {
        if (root != null && root.isArray()) {
            return root;
        }
        return List.of();
    }

    private int countArray(JsonNode root) {
        return root != null && root.isArray() ? root.size() : 0;
    }

    private String textOrDefault(JsonNode json, String field, String defaultValue) {
        JsonNode node = json.get(field);
        return node == null || node.isNull() ? defaultValue : node.asText(defaultValue);
    }
}
