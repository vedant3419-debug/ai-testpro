package com.aitestpro.backend.automation;

import com.aitestpro.backend.domain.enums.SmokeCaseStatus;
import com.aitestpro.backend.domain.enums.SmokeOverallStatus;
import com.aitestpro.backend.dto.automation.SmokeTestCaseResult;
import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Runs allowlisted smoke-test actions only. */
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
        List<SmokeTestCaseResult> cases = new ArrayList<>();
        String screenshotPath = null;
        boolean pageOpened = false;

        WebDriver driver = null;
        String finalUrl = websiteUrl;
        try {
            Files.createDirectories(screenshotsDir);
            driver = createDriver();
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(pageLoadTimeoutSeconds));
            driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(pageLoadTimeoutSeconds));

            for (int idx = 0; idx < steps.size(); idx++) {
                SmokeTestStep step = steps.get(idx);
                int order = idx + 1;
                long stepStart = System.currentTimeMillis();
                try {
                    if (!pageOpened
                            && step.type() != AllowlistedActionType.OPEN
                            && step.type() != AllowlistedActionType.MANUAL_REVIEW) {
                        cases.add(caseResult(
                                step, order, SmokeCaseStatus.BLOCKED,
                                "Blocked: page was not opened",
                                "Prerequisite OPEN did not succeed",
                                System.currentTimeMillis() - stepStart
                        ));
                        continue;
                    }
                    StepOutcome outcome = executeStep(driver, step, websiteUrl);
                    if (step.type() == AllowlistedActionType.OPEN && outcome.status() == SmokeCaseStatus.PASSED) {
                        pageOpened = true;
                    }
                    if (driver != null) {
                        try {
                            String current = driver.getCurrentUrl();
                            if (current != null && !current.isBlank()) {
                                finalUrl = current;
                            }
                        } catch (Exception ignored) {
                            // keep last known finalUrl
                        }
                    }
                    cases.add(caseResult(
                            step, order, outcome.status(),
                            outcome.actual(),
                            outcome.error(),
                            System.currentTimeMillis() - stepStart
                    ));
                    if (outcome.status() == SmokeCaseStatus.FAILED && step.mandatory()) {
                        screenshotPath = captureScreenshot(driver, "fail");
                        appendBlockedRemainder(cases, steps, idx + 1, step.testId());
                        break;
                    }
                } catch (Exception ex) {
                    SmokeCaseStatus status = step.mandatory() ? SmokeCaseStatus.FAILED : SmokeCaseStatus.SKIPPED;
                    cases.add(caseResult(
                            step, order, status,
                            ex.getMessage(),
                            ex.getMessage(),
                            System.currentTimeMillis() - stepStart
                    ));
                    if (status == SmokeCaseStatus.FAILED) {
                        screenshotPath = captureScreenshot(driver, "fail");
                        appendBlockedRemainder(cases, steps, idx + 1, step.testId());
                        break;
                    }
                }
            }
        } catch (Exception ex) {
            log.error("Smoke test engine failed: {}", ex.getMessage(), ex);
            if (driver != null) {
                screenshotPath = captureScreenshot(driver, "error");
            }
            if (cases.isEmpty()) {
                cases.add(new SmokeTestCaseResult(
                        "SMK-000",
                        "Driver startup",
                        "Browser starts successfully",
                        ex.getMessage(),
                        SmokeCaseStatus.FAILED.name(),
                        System.currentTimeMillis() - started,
                        ex.getMessage(),
                        1
                ));
            }
        } finally {
            if (driver != null) {
                try {
                    String current = driver.getCurrentUrl();
                    if (current != null && !current.isBlank()) {
                        finalUrl = current;
                    }
                } catch (Exception ignored) {
                    // ignore
                }
                try {
                    driver.quit();
                } catch (Exception ignored) {
                    // ignore
                }
            }
        }

        return summarize(cases, System.currentTimeMillis() - started, screenshotPath, finalUrl);
    }

    private StepOutcome executeStep(WebDriver driver, SmokeTestStep step, String baseUrl) {
        return switch (step.type()) {
            case OPEN -> {
                driver.get(step.value());
                String landed = driver.getCurrentUrl();
                yield StepOutcome.passed(
                        "Opened " + step.value()
                                + " | Final URL=" + (landed == null ? step.value() : landed)
                );
            }
            case MANUAL_REVIEW -> StepOutcome.skipped(
                    "Manual check — mark Passed / Failed / Skipped in the Smoke Test Results window"
            );
            case WAIT_READY -> {
                WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(pageLoadTimeoutSeconds));
                wait.until(d -> "complete".equals(
                        ((org.openqa.selenium.JavascriptExecutor) d)
                                .executeScript("return document.readyState")
                ));
                yield StepOutcome.passed("document.readyState=complete");
            }
            case ASSERT_TITLE_NOT_EMPTY -> {
                WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(Math.min(15, pageLoadTimeoutSeconds)));
                wait.until(d -> d.getTitle() != null && !d.getTitle().isBlank());
                yield StepOutcome.passed("Title=" + driver.getTitle());
            }
            case ASSERT_BODY_VISIBLE -> {
                WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(Math.min(15, pageLoadTimeoutSeconds)));
                WebElement body = wait.until(ExpectedConditions.visibilityOfElementLocated(By.tagName("body")));
                String text = body.getText();
                if (text == null || text.isBlank()) {
                    yield StepOutcome.passed("Body visible (text sparse / media-heavy page)");
                }
                yield StepOutcome.passed("Body visible (" + Math.min(text.length(), 120) + " chars sampled)");
            }
            case ASSERT_NAV_PRESENT -> findFirstDisplayed(
                    driver,
                    List.of(
                            By.cssSelector("nav"),
                            By.cssSelector("[role='navigation']"),
                            By.cssSelector("header a"),
                            By.cssSelector("a[href]")
                    ),
                    "Navigation landmark or links visible",
                    "No standard navigation landmarks detected on this page"
            );
            case ASSERT_FORM_PRESENT -> findFirstDisplayed(
                    driver,
                    List.of(By.cssSelector("form"), By.cssSelector("[role='form']")),
                    "At least one form is visible",
                    "No form element detected — skipped (site may be SPA without classic forms)"
            );
            case ASSERT_INPUT_PRESENT -> findFirstDisplayed(
                    driver,
                    List.of(
                            By.cssSelector("input:not([type='hidden'])"),
                            By.cssSelector("textarea"),
                            By.cssSelector("[contenteditable='true']")
                    ),
                    "Editable input field is visible",
                    "No visible input fields detected — skipped"
            );
            case ASSERT_BUTTON_ENABLED -> findEnabledButton(driver);
            case SAFE_SAME_HOST_NAV -> safeSameHostNav(driver, baseUrl);
            case SCREENSHOT -> StepOutcome.passed(captureScreenshot(driver, "step"));
            case CLICK, TYPE -> StepOutcome.blocked(
                    "Action reserved for approved plans",
                    step.type() + " is allowlisted but not part of generic smoke pack"
            );
        };
    }

    private StepOutcome findFirstDisplayed(
            WebDriver driver,
            List<By> selectors,
            String passDetailPrefix,
            String skipReason
    ) {
        for (By by : selectors) {
            List<WebElement> elements = driver.findElements(by);
            for (WebElement el : elements) {
                try {
                    if (el.isDisplayed()) {
                        String tag = el.getTagName();
                        return StepOutcome.passed(passDetailPrefix + " (matched <" + tag + ">)");
                    }
                } catch (Exception ignored) {
                    // stale — try next
                }
            }
        }
        return StepOutcome.skipped(skipReason);
    }

    private StepOutcome findEnabledButton(WebDriver driver) {
        List<By> selectors = List.of(
                By.cssSelector("button:not([disabled])"),
                By.cssSelector("input[type='submit']:not([disabled])"),
                By.cssSelector("a[role='button']"),
                By.cssSelector("[role='button']")
        );
        for (By by : selectors) {
            for (WebElement el : driver.findElements(by)) {
                try {
                    if (el.isDisplayed() && el.isEnabled()) {
                        String label = Optional.ofNullable(el.getText()).orElse("").trim();
                        if (label.length() > 40) {
                            label = label.substring(0, 40) + "…";
                        }
                        return StepOutcome.passed("Enabled control found"
                                + (label.isBlank() ? "" : ": " + label));
                    }
                } catch (Exception ignored) {
                    // continue
                }
            }
        }
        return StepOutcome.skipped("No enabled primary action control detected — skipped");
    }

    private StepOutcome safeSameHostNav(WebDriver driver, String baseUrl) {
        String host;
        try {
            host = URI.create(baseUrl).getHost();
        } catch (Exception ex) {
            return StepOutcome.blocked("Invalid base URL host", ex.getMessage());
        }
        if (host == null || host.isBlank()) {
            return StepOutcome.blocked("Missing host", "Cannot validate same-host navigation");
        }

        String current = driver.getCurrentUrl();
        Optional<WebElement> link = driver.findElements(By.cssSelector("a[href]")).stream()
                .filter(el -> {
                    try {
                        if (!el.isDisplayed() || !el.isEnabled()) {
                            return false;
                        }
                        String href = el.getAttribute("href");
                        if (href == null || href.isBlank()) {
                            return false;
                        }
                        if (href.startsWith("javascript:") || href.startsWith("mailto:") || href.startsWith("tel:")) {
                            return false;
                        }
                        URI uri = URI.create(href);
                        String linkHost = uri.getHost();
                        return linkHost != null && linkHost.equalsIgnoreCase(host)
                                && !href.split("#")[0].equalsIgnoreCase(current.split("#")[0]);
                    } catch (Exception ex) {
                        return false;
                    }
                })
                .findFirst();

        if (link.isEmpty()) {
            return StepOutcome.skipped("No safe same-host link found for authorized navigation probe");
        }

        try {
            String href = link.get().getAttribute("href");
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(Math.min(20, pageLoadTimeoutSeconds)));
            link.get().click();
            wait.until(d -> !d.getCurrentUrl().split("#")[0].equalsIgnoreCase(current.split("#")[0])
                    || "complete".equals(((org.openqa.selenium.JavascriptExecutor) d)
                    .executeScript("return document.readyState")));
            String after = driver.getCurrentUrl();
            URI afterUri = URI.create(after);
            if (afterUri.getHost() == null || !afterUri.getHost().equalsIgnoreCase(host)) {
                return StepOutcome.failed(
                        "Navigated off authorized host: " + after,
                        "Left authorized host after click"
                );
            }
            return StepOutcome.passed("Navigated within host to " + after);
        } catch (TimeoutException ex) {
            return StepOutcome.skipped("Navigation click did not change page in time — skipped");
        } catch (Exception ex) {
            return StepOutcome.skipped("Could not complete safe navigation probe: " + ex.getMessage());
        }
    }

    private EngineResult summarize(
            List<SmokeTestCaseResult> cases,
            long durationMs,
            String screenshotPath,
            String finalUrl
    ) {
        int passed = 0;
        int failed = 0;
        int skipped = 0;
        int blocked = 0;
        for (SmokeTestCaseResult c : cases) {
            switch (c.getStatus()) {
                case "PASSED" -> passed++;
                case "FAILED" -> failed++;
                case "SKIPPED" -> skipped++;
                case "BLOCKED" -> blocked++;
                default -> {
                }
            }
        }
        SmokeOverallStatus overall;
        if (failed > 0) {
            overall = SmokeOverallStatus.FAILED;
        } else if (blocked > 0) {
            overall = SmokeOverallStatus.INCOMPLETE;
        } else if (passed == 0 && skipped > 0) {
            overall = SmokeOverallStatus.INCOMPLETE;
        } else {
            overall = SmokeOverallStatus.PASSED;
        }
        // Skipped/blocked never count as passed — already excluded above
        return new EngineResult(
                overall, durationMs, screenshotPath, cases, passed, failed, skipped, blocked, finalUrl
        );
    }

    private void appendBlockedRemainder(
            List<SmokeTestCaseResult> cases,
            List<SmokeTestStep> steps,
            int fromIndex,
            String blockerTestId
    ) {
        for (int i = fromIndex; i < steps.size(); i++) {
            SmokeTestStep remaining = steps.get(i);
            cases.add(caseResult(
                    remaining,
                    i + 1,
                    SmokeCaseStatus.BLOCKED,
                    "Not executed after mandatory failure",
                    "Blocked by failure of " + blockerTestId,
                    0
            ));
        }
    }

    private SmokeTestCaseResult caseResult(
            SmokeTestStep step,
            int order,
            SmokeCaseStatus status,
            String actual,
            String error,
            long durationMs
    ) {
        return new SmokeTestCaseResult(
                step.testId(),
                step.scenario(),
                step.expectedResult(),
                actual,
                status.name(),
                durationMs,
                error,
                order
        );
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

    private record StepOutcome(SmokeCaseStatus status, String actual, String error) {
        static StepOutcome passed(String actual) {
            return new StepOutcome(SmokeCaseStatus.PASSED, actual, null);
        }

        static StepOutcome failed(String actual, String error) {
            return new StepOutcome(SmokeCaseStatus.FAILED, actual, error);
        }

        static StepOutcome skipped(String reason) {
            return new StepOutcome(SmokeCaseStatus.SKIPPED, reason, reason);
        }

        static StepOutcome blocked(String actual, String error) {
            return new StepOutcome(SmokeCaseStatus.BLOCKED, actual, error);
        }
    }

    public record EngineResult(
            SmokeOverallStatus overallStatus,
            long durationMs,
            String screenshotPath,
            List<SmokeTestCaseResult> cases,
            int passedCount,
            int failedCount,
            int skippedCount,
            int blockedCount,
            String finalUrl
    ) {
        public int totalTests() {
            return cases.size();
        }
    }
}
