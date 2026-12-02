package com.aitestpro.backend.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads the gitignored repo-root {@code .env} into the Spring environment.
 * Process environment variables still win. Values are never logged.
 */
public class DotenvEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Path envFile = findEnvFile();
        if (envFile == null) {
            return;
        }
        Map<String, Object> loaded;
        try {
            loaded = parse(envFile);
        } catch (IOException ex) {
            System.err.println("AI TestPro could not read .env: " + ex.getMessage());
            return;
        }
        Map<String, Object> missing = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : loaded.entrySet()) {
            String current = environment.getProperty(entry.getKey());
            if (current == null || current.isBlank()) {
                missing.put(entry.getKey(), entry.getValue());
            }
        }
        if (!missing.isEmpty()) {
            environment.getPropertySources().addLast(new MapPropertySource("aitestproDotenv", missing));
        }
        String password = environment.getProperty("DB_PASSWORD");
        System.out.println("AI TestPro loaded " + envFile.toAbsolutePath()
                + " (DB_PASSWORD " + (password == null || password.isBlank() ? "missing" : "present") + ")");
    }

    static Path findEnvFile() {
        Path dir = Path.of(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        for (int i = 0; i < 5 && dir != null; i++) {
            Path candidate = dir.resolve(".env");
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
            dir = dir.getParent();
        }
        return null;
    }

    static Map<String, Object> parse(Path envFile) throws IOException {
        List<String> lines = Files.readAllLines(envFile, StandardCharsets.UTF_8);
        Map<String, Object> values = new LinkedHashMap<>();
        for (String raw : lines) {
            String line = raw.startsWith("\uFEFF") ? raw.substring(1).trim() : raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq < 1) {
                continue;
            }
            String name = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();
            if (value.length() >= 2
                    && ((value.startsWith("\"") && value.endsWith("\""))
                    || (value.startsWith("'") && value.endsWith("'")))) {
                value = value.substring(1, value.length() - 1);
            }
            values.put(name, value);
        }
        return values;
    }
}
