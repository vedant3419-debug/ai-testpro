package com.aitestpro.backend.service;

import com.aitestpro.backend.dto.HealthResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.Instant;

/**
 * Checks application and database readiness.
 *
 * OOP / Spring concepts:
 * - Dependency Injection: {@link DataSource} is injected via constructor (SOLID: DIP).
 * - Single Responsibility: this class only answers "are we healthy?".
 */
@Service
public class HealthService {

    private static final Logger log = LoggerFactory.getLogger(HealthService.class);

    private final DataSource dataSource;

    public HealthService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public HealthResponse check() {
        String databaseStatus = checkDatabase();
        String overallStatus = "UP".equals(databaseStatus) ? "UP" : "DEGRADED";

        return new HealthResponse(
                overallStatus,
                "AI TestPro Backend",
                databaseStatus,
                Instant.now()
        );
    }

    private String checkDatabase() {
        try (Connection connection = dataSource.getConnection()) {
            boolean valid = connection.isValid(2);
            if (valid) {
                log.debug("Database connection is valid");
                return "UP";
            }
            log.warn("Database connection reported as invalid");
            return "DOWN";
        } catch (Exception ex) {
            log.error("Database health check failed: {}", ex.getMessage());
            return "DOWN";
        }
    }
}
