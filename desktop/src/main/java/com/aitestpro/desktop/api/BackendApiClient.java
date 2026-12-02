package com.aitestpro.desktop.api;

import com.aitestpro.desktop.session.UserSession;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
            user.setEmail(node.path("email").asText(""));
            user.setFullName(node.path("fullName").asText());
            user.setRole(node.path("role").asText());
            user.setLoggedIn(node.path("loggedIn").asBoolean(false));
            users.add(user);
        }
        return users;
    }

    public void deleteUser(long id) throws ApiException {
        sendJson("DELETE", "/api/users/" + id, null, 204);
    }

    public int deleteLoggedInUsers() throws ApiException {
        JsonNode response = sendJson("DELETE", "/api/users/logged-in", null, 200);
        return response.path("deleted").asInt(0);
    }

    public int deleteUsersByRole(String role) throws ApiException {
        JsonNode response = sendJson("DELETE", "/api/users/by-role/" + role, null, 200);
        return response.path("deleted").asInt(0);
    }

    public LoginChallengeDto signup(
            String username,
            String email,
            String password,
            String fullName,
            String role,
            String countryDialCode,
            String nationalNumber,
            String channel
    ) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("username", username);
        body.put("email", email);
        body.put("password", password);
        body.put("fullName", fullName);
        body.put("role", role);
        body.put("channel", channel);
        if (countryDialCode != null && !countryDialCode.isBlank()) {
            body.put("countryDialCode", countryDialCode);
        }
        if (nationalNumber != null && !nationalNumber.isBlank()) {
            body.put("nationalNumber", nationalNumber);
        }
        JsonNode response = sendJson("POST", "/api/auth/signup", body.toString(), 201);
        return mapLoginChallenge(response);
    }

    public LoginChallengeDto login(String usernameOrEmail, String password, String role, String channel)
            throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("usernameOrEmail", usernameOrEmail);
        body.put("password", password);
        body.put("role", role);
        body.put("channel", channel);
        JsonNode response = sendJson("POST", "/api/auth/login", body.toString(), 200);
        return mapLoginChallenge(response);
    }

    private LoginChallengeDto mapLoginChallenge(JsonNode response) {
        LoginChallengeDto dto = new LoginChallengeDto();
        dto.setRequiresOtp(response.path("requiresOtp").asBoolean(true));
        dto.setChallengeId(response.path("challengeId").asText(null));
        dto.setEmailMasked(textOrNull(response, "emailMasked"));
        dto.setPhoneMasked(textOrNull(response, "phoneMasked"));
        dto.setPhoneAvailable(response.path("phoneAvailable").asBoolean(false));
        dto.setMessage(response.path("message").asText(""));
        dto.setStep(response.path("step").asText("LOGIN"));
        dto.setChannel(textOrNull(response, "channel"));
        dto.setDestinationMasked(textOrNull(response, "destinationMasked"));
        dto.setResendAfterSeconds(response.path("resendAfterSeconds").asInt(60));
        dto.setOtpSent(response.path("otpSent").asBoolean(false));
        return dto;
    }

    public JsonNode sendOtp(
            String challengeId,
            String channel,
            String countryDialCode,
            String nationalNumber
    ) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("challengeId", challengeId);
        body.put("channel", channel);
        if (countryDialCode != null && !countryDialCode.isBlank()) {
            body.put("countryDialCode", countryDialCode);
        }
        if (nationalNumber != null && !nationalNumber.isBlank()) {
            body.put("nationalNumber", nationalNumber);
        }
        return sendJson("POST", "/api/auth/otp/send", body.toString(), 200);
    }

    public JsonNode resendOtp(String challengeId, String channel) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("challengeId", challengeId);
        if (channel != null && !channel.isBlank()) {
            body.put("channel", channel);
        }
        return sendJson("POST", "/api/auth/otp/resend", body.toString(), 200);
    }

    public AuthSessionDto verifyOtp(String challengeId, String code) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("challengeId", challengeId);
        body.put("code", code);
        JsonNode response = sendJson("POST", "/api/auth/otp/verify", body.toString(), 200);
        return mapAuthSession(response);
    }

    private static String textOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        String text = value.asText();
        return text == null || text.isBlank() ? null : text;
    }

    public JsonNode forgotPassword(String email) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("email", email);
        return sendJson("POST", "/api/auth/forgot-password", body.toString(), 200);
    }

    public void resetPassword(String token, String newPassword) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("token", token);
        body.put("newPassword", newPassword);
        sendJson("POST", "/api/auth/reset-password", body.toString(), 200);
    }

    public void logout() throws ApiException {
        sendJson("POST", "/api/auth/logout", "{}", 200);
    }

    /** Validates the current Bearer token and returns the signed-in profile. */
    public UserDto fetchCurrentUser() throws ApiException {
        JsonNode node = getJson("/api/auth/me");
        UserDto user = new UserDto();
        user.setId(node.path("id").asLong());
        user.setUsername(node.path("username").asText());
        user.setEmail(node.path("email").asText());
        user.setFullName(node.path("fullName").asText());
        user.setRole(node.path("role").asText());
        return user;
    }

    public void changePassword(String currentPassword, String newPassword) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("currentPassword", currentPassword);
        body.put("newPassword", newPassword);
        sendJson("POST", "/api/auth/change-password", body.toString(), 200);
    }

    public JsonNode getPreferences() throws ApiException {
        return getJson("/api/preferences");
    }

    public JsonNode updatePreferences(String theme, String defaultBrowser) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        if (theme != null) {
            body.put("theme", theme);
        }
        if (defaultBrowser != null) {
            body.put("defaultBrowser", defaultBrowser);
        }
        return sendJson("PUT", "/api/preferences", body.toString(), 200);
    }

    public List<String> demoInboxPreview(String recipient) throws ApiException {
        String path = "/api/auth/demo-inbox";
        if (recipient != null && !recipient.isBlank()) {
            path = path + "?recipient=" + java.net.URLEncoder.encode(recipient, java.nio.charset.StandardCharsets.UTF_8);
        }
        JsonNode root = getJson(path);
        List<String> lines = new ArrayList<>();
        for (JsonNode node : asArray(root)) {
            lines.add(node.path("subject").asText() + " → " + node.path("recipient").asText()
                    + "\n" + node.path("body").asText(""));
        }
        return lines;
    }

    private AuthSessionDto mapAuthSession(JsonNode node) {
        AuthSessionDto dto = new AuthSessionDto();
        dto.setToken(node.path("token").asText());
        dto.setUserId(node.path("userId").asLong());
        dto.setUsername(node.path("username").asText());
        dto.setEmail(node.path("email").asText());
        dto.setFullName(node.path("fullName").asText());
        dto.setRole(node.path("role").asText());
        return dto;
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

    public ProjectDto getProject(long id) throws ApiException {
        return mapProject(getJson("/api/projects/" + id));
    }

    public JsonNode listTestCases(long projectId) throws ApiException {
        return getJson("/api/test-cases?projectId=" + projectId);
    }

    public JsonNode createTestCase(ObjectNode body) throws ApiException {
        return sendJson("POST", "/api/test-cases", body.toString(), 201);
    }

    public JsonNode updateTestCase(long id, ObjectNode body) throws ApiException {
        return sendJson("PUT", "/api/test-cases/" + id, body.toString(), 200);
    }

    public void deleteTestCase(long id) throws ApiException {
        sendJson("DELETE", "/api/test-cases/" + id, null, 204);
    }

    public JsonNode listTestRuns(long projectId) throws ApiException {
        return getJson("/api/test-runs?projectId=" + projectId);
    }

    public JsonNode listAllTestRuns() throws ApiException {
        return getJson("/api/test-runs");
    }

    public JsonNode getTestRun(long id) throws ApiException {
        return getJson("/api/test-runs/" + id);
    }

    public JsonNode createTestRun(ObjectNode body) throws ApiException {
        return sendJson("POST", "/api/test-runs", body.toString(), 201);
    }

    public JsonNode completeTestRun(long runId) throws ApiException {
        return sendJson("POST", "/api/test-runs/" + runId + "/complete", "{}", 200);
    }

    public JsonNode addCaseToTestRun(long runId, long testCaseId) throws ApiException {
        return sendJson("POST", "/api/test-runs/" + runId + "/cases/" + testCaseId, "{}", 200);
    }

    public JsonNode recordRunResult(long resultId, String status, String actualResult) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("status", status);
        if (actualResult == null) {
            body.putNull("actualResult");
        } else {
            body.put("actualResult", actualResult);
        }
        return sendJson("POST", "/api/test-runs/results/" + resultId, body.toString(), 200);
    }

    public JsonNode getRunReport(long runId) throws ApiException {
        return getJson("/api/test-runs/" + runId + "/report");
    }

    public JsonNode listBugs(long projectId) throws ApiException {
        return getJson("/api/bugs?projectId=" + projectId);
    }

    public JsonNode listBugsByTestCase(long testCaseId) throws ApiException {
        return getJson("/api/bugs/by-test-case/" + testCaseId);
    }

    public JsonNode getBug(long id) throws ApiException {
        return getJson("/api/bugs/" + id);
    }

    public JsonNode createBug(ObjectNode body) throws ApiException {
        return sendJson("POST", "/api/bugs", body.toString(), 201);
    }

    public JsonNode updateBug(long id, ObjectNode body) throws ApiException {
        return sendJson("PUT", "/api/bugs/" + id, body.toString(), 200);
    }

    public JsonNode updateBugAssignments(long id, ObjectNode body) throws ApiException {
        return sendJson("PUT", "/api/bugs/" + id + "/assignments", body.toString(), 200);
    }

    public JsonNode addBugComment(long bugId, ObjectNode body) throws ApiException {
        return sendJson("POST", "/api/bugs/" + bugId + "/comments", body.toString(), 201);
    }

    public JsonNode updateBugComment(long bugId, long commentId, ObjectNode body) throws ApiException {
        return sendJson("PUT", "/api/bugs/" + bugId + "/comments/" + commentId, body.toString(), 200);
    }

    public JsonNode deleteBugComment(long bugId, long commentId) throws ApiException {
        return sendJson("DELETE", "/api/bugs/" + bugId + "/comments/" + commentId, null, 200);
    }

    public JsonNode listBugCommentNotifications(Long bugId) throws ApiException {
        String path = bugId == null
                ? "/api/bug-comment-notifications"
                : "/api/bug-comment-notifications?bugId=" + bugId;
        return getJson(path);
    }

    public JsonNode markBugCommentNotificationRead(long notificationId) throws ApiException {
        return sendJson("POST", "/api/bug-comment-notifications/" + notificationId + "/read", "{}", 200);
    }

    public JsonNode createBugSubtask(long bugId, ObjectNode body) throws ApiException {
        return sendJson("POST", "/api/bugs/" + bugId + "/subtasks", body.toString(), 201);
    }

    public JsonNode linkBug(long bugId, ObjectNode body) throws ApiException {
        return sendJson("POST", "/api/bugs/" + bugId + "/links", body.toString(), 201);
    }

    public JsonNode uploadBugAttachment(long bugId, Path file) throws ApiException {
        try {
            String boundary = "----AiTestPro" + System.currentTimeMillis();
            String fileName = file.getFileName().toString();
            byte[] fileBytes = Files.readAllBytes(file);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            String preamble = "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"\r\n"
                    + "Content-Type: application/octet-stream\r\n\r\n";
            baos.write(preamble.getBytes(StandardCharsets.UTF_8));
            baos.write(fileBytes);
            baos.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/bugs/" + bugId + "/attachments"))
                    .timeout(Duration.ofSeconds(60))
                    .header("Accept", "application/json")
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(baos.toByteArray()));
            applyAuth(builder);
            HttpResponse<String> response = send(builder.build());
            ensureSuccess(response, 201);
            return objectMapper.readTree(response.body());
        } catch (ApiException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException("Request interrupted: " + ex.getMessage());
        } catch (Exception ex) {
            throw new ApiException("Attachment upload failed: " + ex.getMessage());
        }
    }

    public void deleteBugAttachment(long bugId, long attachmentId) throws ApiException {
        sendJson("DELETE", "/api/bugs/" + bugId + "/attachments/" + attachmentId, null, 204);
    }

    public JsonNode addBugRetest(long bugId, ObjectNode body) throws ApiException {
        return sendJson("POST", "/api/bugs/" + bugId + "/retests", body.toString(), 201);
    }

    public JsonNode closeBug(long bugId, String closeComment) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("body", closeComment == null ? "" : closeComment);
        return sendJson("POST", "/api/bugs/" + bugId + "/close", body.toString(), 200);
    }

    public JsonNode updateBugStatus(long bugId, String status) throws ApiException {
        return updateBugStatus(bugId, status, null, null);
    }

    public JsonNode updateBugStatus(long bugId, String status, String closeComment) throws ApiException {
        return updateBugStatus(bugId, status, closeComment, null);
    }

    public JsonNode updateBugStatus(
            long bugId,
            String status,
            String closeComment,
            String originalBugPublicId
    ) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("status", status);
        if (closeComment != null && !closeComment.isBlank()) {
            body.put("comment", closeComment);
        }
        if (originalBugPublicId != null && !originalBugPublicId.isBlank()) {
            body.put("originalBugPublicId", originalBugPublicId.trim());
        }
        return sendJson("POST", "/api/bugs/" + bugId + "/status", body.toString(), 200);
    }

    public JsonNode listProjectMembers(long projectId) throws ApiException {
        return getJson("/api/projects/" + projectId + "/members");
    }

    public ObjectMapper mapper() {
        return objectMapper;
    }

    public ProjectDto createProject(
            String name,
            String description,
            String projectType,
            String websiteUrl,
            String buildVersion,
            String platformNotes,
            Long createdByUserId
    ) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("name", name);
        body.put("description", description == null ? "" : description);
        body.put("projectType", projectType == null ? "WEBSITE" : projectType);
        putNullable(body, "websiteUrl", websiteUrl);
        putNullable(body, "buildVersion", buildVersion);
        putNullable(body, "platformNotes", platformNotes);
        if (createdByUserId != null) {
            body.put("createdByUserId", createdByUserId);
        }
        JsonNode response = sendJson("POST", "/api/projects", body.toString(), 201);
        return mapProject(response);
    }

    /** @deprecated Prefer the typed overload. */
    @Deprecated
    public ProjectDto createProject(String name, String description, String websiteUrl, long createdByUserId)
            throws ApiException {
        return createProject(name, description, "WEBSITE", websiteUrl, null, null, createdByUserId);
    }

    public ProjectDto updateProject(
            long id,
            String name,
            String description,
            String projectType,
            String websiteUrl,
            String buildVersion,
            String platformNotes
    ) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("name", name);
        body.put("description", description == null ? "" : description);
        body.put("projectType", projectType == null ? "WEBSITE" : projectType);
        putNullable(body, "websiteUrl", websiteUrl);
        putNullable(body, "buildVersion", buildVersion);
        putNullable(body, "platformNotes", platformNotes);
        JsonNode response = sendJson("PUT", "/api/projects/" + id, body.toString(), 200);
        return mapProject(response);
    }

    /** @deprecated Prefer the typed overload. */
    @Deprecated
    public ProjectDto updateProject(long id, String name, String description, String websiteUrl) throws ApiException {
        return updateProject(id, name, description, "WEBSITE", websiteUrl, null, null);
    }

    private void putNullable(ObjectNode body, String field, String value) {
        if (value == null || value.isBlank()) {
            body.putNull(field);
        } else {
            body.put(field, value);
        }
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

    public DashboardStatsDto getDashboardStats() throws ApiException {
        JsonNode root = getJson("/api/dashboard/stats");
        DashboardStatsDto stats = new DashboardStatsDto();
        stats.setProjects(root.path("projects").asLong(0));
        stats.setRequirements(root.path("requirements").asLong(0));
        stats.setTestCases(root.path("testCases").asLong(0));
        stats.setAutomationPercent(root.path("automationPercent").asInt(0));
        stats.setPassed(root.path("passed").asLong(0));
        stats.setFailed(root.path("failed").asLong(0));
        stats.setSkipped(root.path("skipped").asLong(0));
        stats.setOpenDefects(root.path("openDefects").asLong(0));
        List<DashboardStatsDto.RecentExecution> recent = new ArrayList<>();
        for (JsonNode node : asArray(root.path("recentExecutions"))) {
            DashboardStatsDto.RecentExecution row = new DashboardStatsDto.RecentExecution();
            row.setRunId(node.path("runId").asText(""));
            row.setProjectName(node.path("projectName").asText(""));
            row.setSuite(node.path("suite").asText(""));
            row.setResult(node.path("result").asText(""));
            row.setDuration(node.path("duration").asText(""));
            row.setWhen(node.path("when").asText(""));
            recent.add(row);
        }
        stats.setRecentExecutions(recent);
        return stats;
    }

    public List<JsonNode> getReportCatalog() throws ApiException {
        JsonNode root = getJson("/api/reports/catalog");
        List<JsonNode> list = new ArrayList<>();
        for (JsonNode node : asArray(root)) {
            list.add(node);
        }
        return list;
    }

    public JsonNode getReportKpis(Long projectId) throws ApiException {
        String path = "/api/reports/kpis";
        if (projectId != null) {
            path += "?projectId=" + projectId;
        }
        return getJson(path);
    }

    public JsonNode getReportOverview(Long projectId, String from, String to) throws ApiException {
        StringBuilder path = new StringBuilder("/api/reports/overview?_=");
        appendQuery(path, "projectId", projectId);
        appendQuery(path, "from", from);
        appendQuery(path, "to", to);
        return getJson(path.toString());
    }

    public JsonNode getReportData(
            String reportKey,
            Long projectId,
            String from,
            String to,
            Long testerId,
            Long developerId,
            String priority,
            String severity,
            String status,
            String search,
            String sort,
            String direction,
            int page,
            int pageSize
    ) throws ApiException {
        StringBuilder path = new StringBuilder("/api/reports/data/")
                .append(encode(reportKey))
                .append("?page=").append(page)
                .append("&pageSize=").append(pageSize);
        appendQuery(path, "projectId", projectId);
        appendQuery(path, "from", from);
        appendQuery(path, "to", to);
        appendQuery(path, "testerId", testerId);
        appendQuery(path, "developerId", developerId);
        appendQuery(path, "priority", priority);
        appendQuery(path, "severity", severity);
        appendQuery(path, "status", status);
        appendQuery(path, "search", search);
        appendQuery(path, "sort", sort);
        appendQuery(path, "direction", direction);
        return getJson(path.toString());
    }

    public byte[] exportReport(
            String reportKey,
            String format,
            Long projectId,
            String from,
            String to,
            Long testerId,
            Long developerId,
            String priority,
            String severity,
            String status,
            String search
    ) throws ApiException {
        StringBuilder path = new StringBuilder("/api/reports/data/")
                .append(encode(reportKey))
                .append("/export?format=").append(encode(format == null ? "CSV" : format));
        appendQuery(path, "projectId", projectId);
        appendQuery(path, "from", from);
        appendQuery(path, "to", to);
        appendQuery(path, "testerId", testerId);
        appendQuery(path, "developerId", developerId);
        appendQuery(path, "priority", priority);
        appendQuery(path, "severity", severity);
        appendQuery(path, "status", status);
        appendQuery(path, "search", search);
        return getBytes(path.toString());
    }

    public JsonNode searchReports(String q, String type, Long projectId, int page, int pageSize) throws ApiException {
        StringBuilder path = new StringBuilder("/api/reports/search?page=").append(page)
                .append("&pageSize=").append(pageSize);
        appendQuery(path, "q", q);
        appendQuery(path, "type", type);
        appendQuery(path, "projectId", projectId);
        return getJson(path.toString());
    }

    public List<JsonNode> listReportFilters(String reportKey) throws ApiException {
        String path = "/api/reports/filters";
        if (reportKey != null && !reportKey.isBlank()) {
            path += "?reportKey=" + encode(reportKey);
        }
        JsonNode root = getJson(path);
        List<JsonNode> list = new ArrayList<>();
        for (JsonNode node : asArray(root)) {
            list.add(node);
        }
        return list;
    }

    public JsonNode saveReportFilter(String jsonBody) throws ApiException {
        return sendJson("POST", "/api/reports/filters", jsonBody, 200);
    }

    public void deleteReportFilter(long id) throws ApiException {
        sendJson("DELETE", "/api/reports/filters/" + id, null, 204);
    }

    public List<JsonNode> listReportExportHistory() throws ApiException {
        JsonNode root = getJson("/api/reports/export-history");
        List<JsonNode> list = new ArrayList<>();
        for (JsonNode node : asArray(root)) {
            list.add(node);
        }
        return list;
    }

    public List<JsonNode> getLearnCatalog() throws ApiException {
        JsonNode root = getJson("/api/learn/catalog");
        List<JsonNode> list = new ArrayList<>();
        for (JsonNode node : asArray(root)) {
            list.add(node);
        }
        return list;
    }

    public JsonNode getLearnCatalogPage(int offset, int limit) throws ApiException {
        return getJson("/api/learn/catalog/page?offset=" + offset + "&limit=" + limit);
    }

    public JsonNode loadMoreLearnVideos(int offset, int count) throws ApiException {
        return sendJson("POST", "/api/learn/catalog/more?offset=" + offset + "&count=" + count, "", 200);
    }

    public List<JsonNode> getConnectGroups() throws ApiException {
        JsonNode root = getJson("/api/connect/groups");
        List<JsonNode> list = new ArrayList<>();
        for (JsonNode node : asArray(root)) {
            list.add(node);
        }
        return list;
    }

    public JsonNode createConnectGroup(String jsonBody) throws ApiException {
        return sendJson("POST", "/api/connect/groups", jsonBody, 201);
    }

    public List<JsonNode> getConnectMessages(long groupId) throws ApiException {
        JsonNode root = getJson("/api/connect/groups/" + groupId + "/messages");
        List<JsonNode> list = new ArrayList<>();
        for (JsonNode node : asArray(root)) {
            list.add(node);
        }
        return list;
    }

    public JsonNode postConnectMessage(long groupId, String jsonBody) throws ApiException {
        return sendJson("POST", "/api/connect/groups/" + groupId + "/messages", jsonBody, 200);
    }

    public JsonNode getLearnProgress() throws ApiException {
        return getJson("/api/learn/progress");
    }

    public JsonNode updateLearnProgress(String lessonKey, String status) throws ApiException {
        ObjectNode body = mapper().createObjectNode();
        body.put("status", status);
        return sendJson("POST", "/api/learn/lessons/" + encode(lessonKey) + "/progress", body.toString(), 200);
    }

    // ── Daily execution reports ──────────────────────────────────────────────

    public JsonNode createDailyReport(String json) throws ApiException {
        return sendJson("POST", "/api/daily-reports", json, 201);
    }

    public JsonNode updateDailyReport(long id, String json) throws ApiException {
        return sendJson("PUT", "/api/daily-reports/" + id, json, 200);
    }

    public JsonNode submitDailyReport(long id) throws ApiException {
        return sendJson("POST", "/api/daily-reports/" + id + "/submit", "{}", 200);
    }

    public void deleteDailyReport(long id) throws ApiException {
        sendJson("DELETE", "/api/daily-reports/" + id, null, 204);
    }

    public JsonNode getDailyReport(long id) throws ApiException {
        return getJson("/api/daily-reports/" + id);
    }

    public JsonNode getDailyReportProjectExecution(long projectId, String date, String mode) throws ApiException {
        return getJson("/api/daily-reports/project-execution?projectId=" + projectId
                + "&date=" + encode(date)
                + "&mode=" + encode(mode));
    }

    public JsonNode importDailyReportProject(long reportId, String mode) throws ApiException {
        return importDailyReportProject(reportId, mode, false);
    }

    public JsonNode importDailyReportProject(long reportId, String mode, boolean reset) throws ApiException {
        return sendJson("POST", "/api/daily-reports/" + reportId
                + "/import-project?mode=" + encode(mode) + "&reset=" + reset, "{}", 200);
    }

    public JsonNode ensureDailyReportLines(long reportId, String mode) throws ApiException {
        return sendJson("POST", "/api/daily-reports/" + reportId + "/ensure-lines?mode=" + encode(mode), "{}", 200);
    }

    public JsonNode fetchDailyReportByStatus(long reportId, String statuses, String mode) throws ApiException {
        return fetchDailyReportByStatus(reportId, statuses, mode, true);
    }

    public JsonNode fetchDailyReportByStatus(long reportId, String statuses, String mode, boolean replace)
            throws ApiException {
        return sendJson("POST", "/api/daily-reports/" + reportId
                + "/fetch-status?statuses=" + encode(statuses)
                + "&mode=" + encode(mode)
                + "&replace=" + replace, "{}", 200);
    }

    public JsonNode lookupDailyReportTestCase(long projectId, String testCaseRef, String preferredStatus) throws ApiException {
        String path = "/api/daily-reports/lookup/test-case?projectId=" + projectId
                + "&testCaseRef=" + encode(testCaseRef);
        if (preferredStatus != null && !preferredStatus.isBlank()) {
            path += "&preferredStatus=" + encode(preferredStatus);
        }
        return getJson(path);
    }

    public JsonNode removeDailyReportLines(long id, java.util.Collection<Long> lineIds) throws ApiException {
        ObjectMapper mapper = mapper();
        var arr = mapper.createArrayNode();
        for (Long lineId : lineIds) {
            arr.add(lineId);
        }
        return sendJson("POST", "/api/daily-reports/" + id + "/lines/remove", arr.toString(), 200);
    }

    public List<JsonNode> searchDailyReports(
            Long projectId,
            Long testerId,
            String status,
            String from,
            String to,
            String q
    ) throws ApiException {
        StringBuilder path = new StringBuilder("/api/daily-reports?");
        boolean first = true;
        first = appendDailyReportQuery(path, first, "projectId", projectId);
        first = appendDailyReportQuery(path, first, "testerId", testerId);
        first = appendDailyReportQuery(path, first, "status", status);
        first = appendDailyReportQuery(path, first, "from", from);
        first = appendDailyReportQuery(path, first, "to", to);
        first = appendDailyReportQuery(path, first, "q", q);
        if (first) {
            path = new StringBuilder("/api/daily-reports");
        }
        JsonNode root = getJson(path.toString());
        List<JsonNode> items = new ArrayList<>();
        for (JsonNode node : asArray(root)) {
            items.add(node);
        }
        return items;
    }

    private boolean appendDailyReportQuery(StringBuilder path, boolean first, String name, Object value) {
        if (value == null) {
            return first;
        }
        String text = String.valueOf(value);
        if (text.isBlank()) {
            return first;
        }
        if (!first) {
            path.append('&');
        }
        path.append(name).append('=').append(encode(text));
        return false;
    }

    public JsonNode duplicateDailyReport(long id) throws ApiException {
        return sendJson("POST", "/api/daily-reports/" + id + "/duplicate", "{}", 201);
    }

    public JsonNode lookupDailyReportBug(String bugPublicId) throws ApiException {
        return lookupDailyReportBug(bugPublicId, null);
    }

    public JsonNode lookupDailyReportBug(String bugPublicId, Long projectId) throws ApiException {
        String path = "/api/daily-reports/lookup/bug?bugPublicId=" + encode(bugPublicId);
        if (projectId != null && projectId > 0) {
            path += "&projectId=" + projectId;
        }
        return getJson(path);
    }

    public JsonNode addDailyReportFailedByBug(long id, String json) throws ApiException {
        return sendJson("POST", "/api/daily-reports/" + id + "/failed-by-bug", json, 200);
    }

    public JsonNode addDailyReportPassed(long id, String json) throws ApiException {
        return sendJson("POST", "/api/daily-reports/" + id + "/passed", json, 200);
    }

    public JsonNode addDailyReportSkipped(long id, String json) throws ApiException {
        return sendJson("POST", "/api/daily-reports/" + id + "/skipped", json, 200);
    }

    public JsonNode removeDailyReportLine(long id, long lineId) throws ApiException {
        return sendJson("DELETE", "/api/daily-reports/" + id + "/lines/" + lineId, null, 200);
    }

    public JsonNode uploadDailyReportAttachment(long id, Path file) throws ApiException {
        try {
            String boundary = "----AiTestProDr" + System.currentTimeMillis();
            String fileName = file.getFileName().toString();
            byte[] fileBytes = Files.readAllBytes(file);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            String preamble = "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"\r\n"
                    + "Content-Type: application/octet-stream\r\n\r\n";
            baos.write(preamble.getBytes(StandardCharsets.UTF_8));
            baos.write(fileBytes);
            baos.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/daily-reports/" + id + "/attachments"))
                    .timeout(Duration.ofSeconds(60))
                    .header("Accept", "application/json")
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(baos.toByteArray()));
            applyAuth(builder);
            HttpResponse<String> response = send(builder.build());
            ensureSuccess(response, 201);
            return objectMapper.readTree(response.body());
        } catch (ApiException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException("Request interrupted: " + ex.getMessage());
        } catch (Exception ex) {
            throw new ApiException("Daily report attachment upload failed: " + ex.getMessage());
        }
    }

    public byte[] downloadDailyReportAttachment(long id, long attachmentId) throws ApiException {
        return getBytes("/api/daily-reports/" + id + "/attachments/" + attachmentId + "/download");
    }

    public void deleteDailyReportAttachment(long id, long attachmentId) throws ApiException {
        sendJson("DELETE", "/api/daily-reports/" + id + "/attachments/" + attachmentId, null, 204);
    }

    public JsonNode compareDailyReports(long projectId, String from, String to) throws ApiException {
        return getJson("/api/daily-reports/compare?projectId=" + projectId
                + "&from=" + encode(from) + "&to=" + encode(to));
    }

    public byte[] downloadDailyReportComparePdf(long projectId, String from, String to) throws ApiException {
        return getBytes("/api/daily-reports/compare/pdf?projectId=" + projectId
                + "&from=" + encode(from) + "&to=" + encode(to));
    }

    public JsonNode dailyReportAnalytics(long projectId, String from, String to) throws ApiException {
        return getJson("/api/daily-reports/analytics?projectId=" + projectId
                + "&from=" + encode(from) + "&to=" + encode(to));
    }

    public JsonNode shareDailyReport(long id, String json) throws ApiException {
        return sendJson("POST", "/api/daily-reports/" + id + "/share", json, 200);
    }

    public byte[] downloadDailyReportPdf(long id) throws ApiException {
        return getBytes("/api/daily-reports/" + id + "/pdf");
    }

    public JsonNode getLearnEngagement(String lessonKey) throws ApiException {
        return getJson("/api/learn/lessons/" + encode(lessonKey) + "/engagement");
    }

    public JsonNode toggleLearnLike(String lessonKey) throws ApiException {
        return sendJson("POST", "/api/learn/lessons/" + encode(lessonKey) + "/like", "", 200);
    }

    public JsonNode addLearnComment(String lessonKey, String jsonBody) throws ApiException {
        return sendJson("POST", "/api/learn/lessons/" + encode(lessonKey) + "/comments", jsonBody, 200);
    }

    public JsonNode deleteLearnComment(String lessonKey, long commentId) throws ApiException {
        return sendJson("DELETE", "/api/learn/lessons/" + encode(lessonKey) + "/comments/" + commentId, null, 200);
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
        result.setFinalUrl(response.hasNonNull("finalUrl")
                ? response.get("finalUrl").asText()
                : response.path("websiteUrl").asText(""));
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

    public String analyzeRequirement(String requirementText) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("requirementText", requirementText);
        JsonNode response = sendJson("POST", "/api/ai/analyze", body.toString(), 200, Duration.ofSeconds(120));
        return response.path("analysis").asText("");
    }

    public List<GeneratedTestCaseDto> generateTestCases(String requirementText, List<String> types)
            throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("requirementText", requirementText);
        var typesNode = body.putArray("types");
        for (String type : types) {
            typesNode.add(type);
        }
        JsonNode response = sendJson(
                "POST", "/api/ai/generate-test-cases", body.toString(), 200, Duration.ofSeconds(120)
        );
        return mapGeneratedCases(response);
    }

    /** Draft batch or “Need More?” — optional POSITIVE/NEGATIVE filter, skips duplicate titles. */
    public GenerateBatchResult generateBatch(
            String requirementText,
            List<String> existingTitles,
            int batchSize
    ) throws ApiException {
        return generateBatch(requirementText, existingTitles, batchSize, null);
    }

    public GenerateBatchResult generateBatch(
            String requirementText,
            List<String> existingTitles,
            int batchSize,
            String caseType
    ) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("requirementText", requirementText);
        body.put("batchSize", batchSize);
        if (caseType != null && !caseType.isBlank()) {
            body.put("caseType", caseType);
        }
        var titles = body.putArray("existingTitles");
        if (existingTitles != null) {
            for (String t : existingTitles) {
                titles.add(t);
            }
        }
        JsonNode response = sendJson(
                "POST", "/api/ai/generate-batch", body.toString(), 200, Duration.ofSeconds(120)
        );
        GenerateBatchResult result = new GenerateBatchResult();
        result.setProvider(response.path("provider").asText(""));
        result.setMessage(response.hasNonNull("message") ? response.get("message").asText() : null);
        result.setCases(mapGeneratedCases(response));
        return result;
    }

    /** Taskcase AI Generator — walkthrough + up to 10 cases. */
    public GenerateGuideResult generateGuide(String situationText) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("situationText", situationText);
        JsonNode response = sendJson(
                "POST", "/api/ai/generate-guide", body.toString(), 200, Duration.ofSeconds(120)
        );
        GenerateGuideResult result = new GenerateGuideResult();
        result.setProvider(response.path("provider").asText(""));
        result.setStepsToFollow(response.path("stepsToFollow").asText(""));
        result.setMessage(response.hasNonNull("message") ? response.get("message").asText() : null);
        result.setCases(mapGeneratedCases(response));
        return result;
    }

    private List<GeneratedTestCaseDto> mapGeneratedCases(JsonNode response) {
        List<GeneratedTestCaseDto> cases = new ArrayList<>();
        for (JsonNode node : asArray(response.path("cases"))) {
            GeneratedTestCaseDto c = new GeneratedTestCaseDto();
            c.setId(node.path("id").asText());
            c.setType(node.path("type").asText());
            c.setTitle(node.path("title").asText());
            c.setPriority(node.path("priority").asText("MEDIUM"));
            c.setSteps(node.path("steps").asText(""));
            c.setExpectedResult(node.path("expectedResult").asText(""));
            c.setReviewStatus("Needs review");
            cases.add(c);
        }
        return cases;
    }

    public List<RequirementDto> listRequirements(long projectId) throws ApiException {
        JsonNode root = getJson("/api/requirements?projectId=" + projectId);
        List<RequirementDto> requirements = new ArrayList<>();
        for (JsonNode node : asArray(root)) {
            requirements.add(mapRequirement(node));
        }
        return requirements;
    }

    public RequirementDto getRequirement(long id) throws ApiException {
        return mapRequirement(getJson("/api/requirements/" + id));
    }

    public RequirementDto createRequirement(
            long projectId,
            String title,
            String description,
            String priority,
            long createdByUserId
    ) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("projectId", projectId);
        body.put("title", title);
        body.put("description", description);
        body.put("priority", priority);
        body.put("createdByUserId", createdByUserId);
        JsonNode response = sendJson("POST", "/api/requirements", body.toString(), 201);
        return mapRequirement(response);
    }

    public RequirementDto updateRequirement(
            long id,
            String title,
            String description,
            String priority,
            String status,
            long changedByUserId,
            String changeSummary
    ) throws ApiException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("title", title);
        body.put("description", description);
        body.put("priority", priority);
        body.put("status", status);
        body.put("changedByUserId", changedByUserId);
        if (changeSummary == null || changeSummary.isBlank()) {
            body.putNull("changeSummary");
        } else {
            body.put("changeSummary", changeSummary);
        }
        JsonNode response = sendJson("PUT", "/api/requirements/" + id, body.toString(), 200);
        return mapRequirement(response);
    }

    public void deleteRequirement(long id) throws ApiException {
        sendJson("DELETE", "/api/requirements/" + id, "", 204);
    }

    private RequirementDto mapRequirement(JsonNode node) {
        RequirementDto dto = new RequirementDto();
        dto.setId(node.path("id").asLong());
        dto.setProjectId(node.path("projectId").asLong());
        dto.setTitle(node.path("title").asText());
        dto.setDescription(node.path("description").asText(""));
        dto.setPriority(node.path("priority").asText());
        dto.setStatus(node.path("status").asText());
        dto.setVersionNo(node.path("versionNo").asInt(1));
        dto.setCreatedByUserId(node.path("createdByUserId").asLong());
        dto.setCreatedByUsername(node.path("createdByUsername").asText(""));
        dto.setCreatedAt(node.path("createdAt").asText(""));
        dto.setUpdatedAt(node.path("updatedAt").asText(""));
        return dto;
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
        project.setProjectType(node.path("projectType").asText("WEBSITE"));
        project.setBuildVersion(node.path("buildVersion").asText(""));
        project.setPlatformNotes(node.path("platformNotes").asText(""));
        project.setUpdatedAt(node.path("updatedAt").asText(""));
        project.setDeleted(node.path("deleted").asBoolean(false));
        project.setDeletedAt(node.hasNonNull("deletedAt") ? node.get("deletedAt").asText() : null);
        project.setDeletedByUsername(node.path("deletedByUsername").asText(""));
        if (node.has("lastUpdatedByUserId") && !node.path("lastUpdatedByUserId").isNull()) {
            project.setLastUpdatedByUserId(node.path("lastUpdatedByUserId").asLong());
        }
        project.setLastUpdatedByName(node.path("lastUpdatedByName").asText(""));
        project.setLastUpdatedByRole(node.path("lastUpdatedByRole").asText(""));
        project.setChangedByDeveloper(node.path("changedByDeveloper").asBoolean(false));
        return project;
    }

    private void applyAuth(HttpRequest.Builder builder) {
        String token = UserSession.getToken();
        if (token != null && !token.isBlank()) {
            builder.header("Authorization", "Bearer " + token);
        }
    }

    private void appendQuery(StringBuilder path, String name, Object value) {
        if (value == null) {
            return;
        }
        String text = String.valueOf(value);
        if (text.isBlank()) {
            return;
        }
        path.append('&').append(name).append('=').append(encode(text));
    }

    private String encode(String value) {
        return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private byte[] getBytes(String path) throws ApiException {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(120))
                    .GET()
                    .header("Accept", "*/*");
            applyAuth(builder);
            HttpResponse<byte[]> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                String details = new String(response.body() == null ? new byte[0] : response.body(), StandardCharsets.UTF_8);
                throw new ApiException("Export failed (HTTP " + response.statusCode() + "): " + details,
                        response.statusCode());
            }
            return response.body() == null ? new byte[0] : response.body();
        } catch (ApiException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException("Request interrupted: " + ex.getMessage());
        } catch (Exception ex) {
            throw new ApiException("Request failed: " + ex.getMessage());
        }
    }

    private JsonNode getJson(String path) throws ApiException {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .header("Accept", "application/json");
            applyAuth(builder);
            HttpResponse<String> response = send(builder.build());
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
            applyAuth(builder);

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

