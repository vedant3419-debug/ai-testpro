package com.aitestpro.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the AI TestPro Spring Boot backend.
 *
 * OOP note: This class is a Spring Boot application bootstrap class.
 * {@code @SpringBootApplication} enables component scanning, auto-configuration,
 * and configuration properties in one place (Dependency Injection starts here).
 */
@SpringBootApplication
public class AiTestProBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiTestProBackendApplication.class, args);
    }
}
