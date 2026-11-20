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

    public void deleteProject(long id) throws ApiException {
        sendJson("DELETE", "/api/projects/" + id, null, 204);
    }

    public SmokeTestResultDto runSmokeTest(long projectId) throws ApiException {
        // Selenium runs can take a while
        JsonNode response = sendJson("POST", "/api/projects/" + projectId + "/smoke-test", "", 200, Duration.ofSeconds(120));
        SmokeTestResultDto result = new SmokeTestResultDto();
        result.setProjectId(response.path("projectId").asLong());
        result.setProjectName(response.path("projectName").asText());
        result.setWebsiteUrl(response.path("websiteUrl").asText());
        result.setStatus(response.path("status").asText());
        result.setDurationMs(response.path("durationMs").asLong());
        result.setScreenshotPath(response.hasNonNull("screenshotPath") ? response.get("screenshotPath").asText() : null);
        result.setMessage(response.path("message").asText());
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
                builder.DELETE();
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
            if (error.has("message")) {
                details = error.get("message").asText();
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
