package com.aitestpro.desktop.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * HTTP client used by the Swing UI to talk to the Spring Boot backend.
 *
 * OOP concepts:
 * - Encapsulation: URL and HTTP details are hidden behind a simple method.
 * - Single Responsibility: only responsible for API communication.
 *
 * Important: call this from a background thread, never from the Swing EDT.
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

    public HealthCheckResult checkHealth() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/health"))
                    .timeout(Duration.ofSeconds(8))
                    .GET()
                    .header("Accept", "application/json")
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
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

    private String textOrDefault(JsonNode json, String field, String defaultValue) {
        JsonNode node = json.get(field);
        return node == null || node.isNull() ? defaultValue : node.asText(defaultValue);
    }
}
