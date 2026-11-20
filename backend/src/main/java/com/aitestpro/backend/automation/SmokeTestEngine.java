package com.aitestpro.backend.automation;

import com.aitestpro.backend.dto.automation.SmokeTestStepResult;
import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Controlled Selenium runner.
 * Executes only {@link AllowlistedActionType} steps — never arbitrary Java.
 */
@Component
public class SmokeTestEngine {

    private static final Logger log = LoggerFactory.getLogger(SmokeTestEngine.class);

    private final Path screenshotsDir;
    private final boolean headless;
    private final int pageLoadTimeoutSeconds;

    public SmokeTestEngine(
            @Value("${aitestpro.automation.screenshots-dir:${user.home}/.ai-testpro/screenshots}") String screenshotsDir,
            @Value("${aitestpro.automation.headless:true}") boolean headless,
            @Value("${aitestpro.automation.page-load-timeout-seconds:40}") int pageLoadTimeoutSeconds
    ) {
        this.screenshotsDir = Path.of(screenshotsDir);
        this.headless = headless;
        this.pageLoadTimeoutSeconds = pageLoadTimeoutSeconds;
    }

    public EngineResult run(String websiteUrl, List<SmokeTestStep> steps) {
        long started = System.currentTimeMillis();
        List<SmokeTestStepResult> stepResults = new ArrayList<>();
        String screenshotPath = null;
        boolean failed = false;
        String failureMessage = null;

        WebDriver driver = null;
        try {
            Files.createDirectories(screenshotsDir);
            driver = createDriver();
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(pageLoadTimeoutSeconds));
            driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(pageLoadTimeoutSeconds));

            for (SmokeTestStep step : steps) {
                long stepStart = System.currentTimeMillis();
                try {
                    String detail = executeStep(driver, step);
                    stepResults.add(new SmokeTestStepResult(
                            step.type().name(),
                            step.description(),
                            "PASSED",
                            detail,
                            System.currentTimeMillis() - stepStart
                    ));
                } catch (Exception ex) {
                    failed = true;
                    failureMessage = ex.getMessage();
                    stepResults.add(new SmokeTestStepResult(
                            step.type().name(),
                            step.description(),
                            "FAILED",
                            ex.getMessage(),
                            System.currentTimeMillis() - stepStart
                    ));
                    screenshotPath = captureScreenshot(driver, "fail");
                    break;
                }
            }
        } catch (Exception ex) {
            failed = true;
            failureMessage = ex.getMessage();
            log.error("Smoke test engine failed before/during run: {}", ex.getMessage(), ex);
            if (driver != null) {
                screenshotPath = captureScreenshot(driver, "error");
            }
            stepResults.add(new SmokeTestStepResult(
                    "ENGINE",
                    "Driver startup / navigation",
                    "FAILED",
                    ex.getMessage(),
                    System.currentTimeMillis() - started
            ));
        } finally {
            if (driver != null) {
                try {
                    driver.quit();
                } catch (Exception ignored) {
                    // ignore close errors
                }
            }
        }

        return new EngineResult(
                failed ? "FAILED" : "PASSED",
                System.currentTimeMillis() - started,
                screenshotPath,
                failureMessage,
                stepResults
        );
    }

    private String executeStep(WebDriver driver, SmokeTestStep step) {
        return switch (step.type()) {
            case OPEN -> {
                driver.get(step.value());
                yield "Opened " + step.value();
            }
            case WAIT_READY -> {
                WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(pageLoadTimeoutSeconds));
                wait.until(d -> "complete".equals(
                        ((org.openqa.selenium.JavascriptExecutor) d)
                                .executeScript("return document.readyState")
                ));
                yield "document.readyState=complete";
            }
            case ASSERT_TITLE_NOT_EMPTY -> {
                String title = driver.getTitle();
                if (title == null || title.isBlank()) {
                    throw new IllegalStateException("Page title was empty");
                }
                yield "Title=" + title;
            }
            case ASSERT_BODY_VISIBLE -> {
                WebElement body = driver.findElement(By.tagName("body"));
                if (!body.isDisplayed()) {
                    throw new IllegalStateException("Body element is not visible");
                }
                String text = body.getText();
                if (text == null || text.isBlank()) {
                    // Some sites are heavily JS/image based; still accept visible body DOM
                    yield "Body visible (text sparse)";
                }
                yield "Body visible (" + Math.min(text.length(), 80) + "+ chars)";
            }
            case SCREENSHOT -> captureScreenshot(driver, "step");
            case CLICK, TYPE -> throw new UnsupportedOperationException(
                    step.type() + " is allowlisted but not used in Phase A smoke pack"
            );
        };
    }

    private WebDriver createDriver() {
        ChromeOptions options = new ChromeOptions();
        if (headless) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=1366,768");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-notifications");
        options.addArguments("--disable-popup-blocking");
        // Reduce automation banners / noise
        options.setExperimentalOption("excludeSwitches", List.of("enable-automation"));
        return new ChromeDriver(options);
    }

    private String captureScreenshot(WebDriver driver, String reason) {
        try {
            if (!(driver instanceof TakesScreenshot takesScreenshot)) {
                return null;
            }
            byte[] bytes = takesScreenshot.getScreenshotAs(OutputType.BYTES);
            String fileName = "smoke-" + reason + "-"
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"))
                    + ".png";
            Path file = screenshotsDir.resolve(fileName);
            Files.write(file, bytes);
            return file.toAbsolutePath().toString();
        } catch (IOException | RuntimeException ex) {
            log.warn("Could not capture screenshot: {}", ex.getMessage());
            return null;
        }
    }

    public record EngineResult(
            String status,
            long durationMs,
            String screenshotPath,
            String failureMessage,
            List<SmokeTestStepResult> steps
    ) {
    }
}
