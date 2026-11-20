package com.aitestpro.backend.service;

import com.aitestpro.backend.domain.DataOperationLog;
import com.aitestpro.backend.dto.datamanagement.DatabaseVerificationResponse;
import com.aitestpro.backend.repository.ProjectRepository;
import com.aitestpro.backend.repository.RequirementRepository;
import com.aitestpro.backend.repository.SmokeTestRunRepository;
import com.aitestpro.backend.repository.TestingSessionRepository;
import com.aitestpro.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DatabaseVerificationService {

    private final DataSource dataSource;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final RequirementRepository requirementRepository;
    private final TestingSessionRepository testingSessionRepository;
    private final SmokeTestRunRepository smokeTestRunRepository;
    private final DataOperationLogService dataOperationLogService;

    @Value("${spring.datasource.url:}")
    private String datasourceUrl;

    private volatile String lastDatabaseError;

    public DatabaseVerificationService(
            DataSource dataSource,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            RequirementRepository requirementRepository,
            TestingSessionRepository testingSessionRepository,
            SmokeTestRunRepository smokeTestRunRepository,
            DataOperationLogService dataOperationLogService
    ) {
        this.dataSource = dataSource;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.requirementRepository = requirementRepository;
        this.testingSessionRepository = testingSessionRepository;
        this.smokeTestRunRepository = smokeTestRunRepository;
        this.dataOperationLogService = dataOperationLogService;
    }

    public DatabaseVerificationResponse verify() {
        Instant checkedAt = Instant.now();
        try (Connection connection = dataSource.getConnection()) {
            String databaseName = connection.getCatalog();
            if (databaseName == null || databaseName.isBlank()) {
                databaseName = extractDatabaseName(datasourceUrl);
            }
            List<String> tables = listTables(connection);
            Map<String, Long> counts = new LinkedHashMap<>();
            counts.put("projects_active", projectRepository.countByDeletedAtIsNull());
            counts.put("projects_recycle_bin", projectRepository.countByDeletedAtIsNotNull());
            counts.put("users", userRepository.count());
            counts.put("requirements", requirementRepository.count());
            counts.put("testing_sessions", testingSessionRepository.count());
            counts.put("smoke_test_runs", smokeTestRunRepository.count());

            DataOperationLog latest = dataOperationLogService.findLatest();
            String lastOp = latest == null
                    ? "None yet"
                    : latest.getOperation() + " · " + latest.getRecordType() + " #" + latest.getRecordId()
                    + " (" + latest.getRecordName() + ")";
            Instant lastOpAt = latest == null ? null : latest.getCreatedAt();

            lastDatabaseError = null;
            return new DatabaseVerificationResponse(
                    true,
                    databaseName,
                    "UP",
                    tables,
                    counts,
                    lastOp,
                    lastOpAt,
                    null,
                    checkedAt
            );
        } catch (Exception ex) {
            lastDatabaseError = sanitize(ex.getMessage());
            return new DatabaseVerificationResponse(
                    false,
                    extractDatabaseName(datasourceUrl),
                    "DOWN",
                    List.of(),
                    Map.of(),
                    null,
                    null,
                    lastDatabaseError,
                    checkedAt
            );
        }
    }

    public String getLastDatabaseError() {
        return lastDatabaseError;
    }

    private List<String> listTables(Connection connection) throws Exception {
        List<String> tables = new ArrayList<>();
        DatabaseMetaData meta = connection.getMetaData();
        try (ResultSet rs = meta.getTables(connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
            while (rs.next()) {
                tables.add(rs.getString("TABLE_NAME"));
            }
        }
        tables.sort(String.CASE_INSENSITIVE_ORDER);
        return tables;
    }

    private String extractDatabaseName(String url) {
        if (url == null || url.isBlank()) {
            return "unknown";
        }
        int start = url.lastIndexOf('/');
        if (start < 0 || start + 1 >= url.length()) {
            return "unknown";
        }
        String rest = url.substring(start + 1);
        int q = rest.indexOf('?');
        return q >= 0 ? rest.substring(0, q) : rest;
    }

    private String sanitize(String message) {
        if (message == null) {
            return "Database connection failed";
        }
        // Never leak credentials that may appear in JDBC URLs.
        return message.replaceAll("(?i)password=[^;&\\s]+", "password=***");
    }
}
