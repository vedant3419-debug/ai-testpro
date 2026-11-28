package com.aitestpro.backend.service.learn;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Curated New-Tester → Expert journey with software-testing videos from YouTube.
 * Every lesson has a {@code thumbnailVideoId} so the UI always has a cover image.
 * Enum constant names are stable (used as progress / like keys).
 */
public enum LearnCatalog {

    // ── 1. New Tester ─────────────────────────────────────────────────────
    L01_WHAT_IS_TESTING(
            "new", "1. New Tester", 1,
            "What is Software Testing?",
            "Start here: understand why testing exists and what a tester actually does.",
            "https://youtu.be/kDLTBX56Jsk", "VIDEO", "kDLTBX56Jsk", "kDLTBX56Jsk"),
    L19_TESTING_TYPES_WHY(
            "new", "1. New Tester", 2,
            "What Is Software Testing? Types & Why It Matters",
            "Clear overview of testing goals, types, and how quality work fits real projects.",
            "https://youtu.be/LwcjkBu8Me0", "VIDEO", "LwcjkBu8Me0", "LwcjkBu8Me0"),
    L02_BOOTCAMP_PLAYLIST(
            "new", "1. New Tester", 3,
            "Software Testing Bootcamp (Full Playlist)",
            "Complete beginner bootcamp — fundamentals with practical examples. Work through videos in order.",
            "https://youtube.com/playlist?list=PLL34mf651faM_nn8uKlnwbQPw5zSh_F84", "PLAYLIST",
            null, "kDLTBX56Jsk"),
    L03_QA_VS_TESTING(
            "new", "1. New Tester", 4,
            "What is Software Testing (Beginner Guide)",
            "Plain-language intro to QA vs Testing and how to start as a new tester.",
            "https://youtu.be/dO9hKr-jx8M", "VIDEO", "dO9hKr-jx8M", "dO9hKr-jx8M"),
    L04_MANUAL_BASICS(
            "new", "1. New Tester", 5,
            "Manual Testing Basics",
            "Learn how testers explore apps, write cases, and report results without automation.",
            "https://youtu.be/GESbqV9A7Ak", "VIDEO", "GESbqV9A7Ak", "GESbqV9A7Ak"),
    L20_MANUAL_INTRO_DEEP(
            "new", "1. New Tester", 6,
            "Manual Testing Introduction (Deep Dive)",
            "Long-form intro covering quality, defects, and common manual test types from scratch.",
            "https://youtu.be/l1RmWL5Yp-k", "VIDEO", "l1RmWL5Yp-k", "l1RmWL5Yp-k"),
    L21_QA_FULL_GUIDE(
            "new", "1. New Tester", 7,
            "Complete Software Testing Tutorial for Beginners",
            "End-to-end beginner guide: planning, cases, manual vs automation, and how QA teams work.",
            "https://youtu.be/23q5Qj3zI18", "VIDEO", "23q5Qj3zI18", "23q5Qj3zI18"),

    // ── 2. Foundations ────────────────────────────────────────────────────
    L05_SDLC_TESTING(
            "foundations", "2. Foundations", 8,
            "Testing in the Software Lifecycle",
            "See where testing fits in SDLC / Agile and why early testing saves cost.",
            "https://youtu.be/7mMK5P0doTs", "VIDEO", "7mMK5P0doTs", "7mMK5P0doTs"),
    L22_STLC_PHASES(
            "foundations", "2. Foundations", 9,
            "STLC — Software Testing Life Cycle (6 Phases)",
            "Requirement analysis → planning → cases → environment → execution → closure.",
            "https://youtu.be/4uOpuyLqFeM", "VIDEO", "4uOpuyLqFeM", "4uOpuyLqFeM"),
    L23_SDLC_VS_STLC(
            "foundations", "2. Foundations", 10,
            "SDLC vs STLC Explained for Beginners",
            "Compare development and testing life cycles with real-world examples.",
            "https://youtu.be/eZbnX0gF8l8", "VIDEO", "eZbnX0gF8l8", "eZbnX0gF8l8"),
    L06_TEST_TYPES(
            "foundations", "2. Foundations", 11,
            "Test Levels & Types Playlist",
            "Functional, regression, smoke, and more — build a clear mental model of test types.",
            "https://youtube.com/playlist?list=PLNvmTlrQ-tBUrtqZ7T29KIS7lu8IPdOOG", "PLAYLIST",
            null, "7mMK5P0doTs"),
    L07_ISTQB_INTRO(
            "foundations", "2. Foundations", 12,
            "ISTQB Foundation Concepts (Intro)",
            "Certification-oriented fundamentals that employers often expect.",
            "https://youtu.be/Wq32xCWr_F4", "VIDEO", "Wq32xCWr_F4", "Wq32xCWr_F4"),
    L24_ISTQB_TEST_PROCESS(
            "foundations", "2. Foundations", 13,
            "ISTQB Test Process — Planning to Execution",
            "Walk through planning, design, implementation, execution, and completion activities.",
            "https://youtu.be/RtMcWvHu9Zg", "VIDEO", "RtMcWvHu9Zg", "RtMcWvHu9Zg"),
    L25_ISTQB_PLAYLIST(
            "foundations", "2. Foundations", 14,
            "ISTQB Foundation Syllabus Playlist",
            "End-to-end Foundation syllabus tutorials with tips and sample questions.",
            "https://youtube.com/playlist?list=PLj5VKaW115t1o1hk5ZbNWFr4sW5mBpvmv", "PLAYLIST",
            null, "Wq32xCWr_F4"),

    // ── 3. Hands-on Practice ──────────────────────────────────────────────
    L26_WHAT_IS_TEST_CASE(
            "practice", "3. Hands-on Practice", 15,
            "What is a Test Case?",
            "Learn test-case structure: ID, steps, data, expected vs actual, and status.",
            "https://youtu.be/8hPRi4CHUZM", "VIDEO", "8hPRi4CHUZM", "8hPRi4CHUZM"),
    L08_TEST_CASES(
            "practice", "3. Hands-on Practice", 16,
            "Writing Strong Test Cases",
            "Turn requirements into clear, repeatable test cases — the skill AI TestPro is built around.",
            "https://youtu.be/jydYq7oAtD8", "VIDEO", "jydYq7oAtD8", "jydYq7oAtD8"),
    L27_TEST_DOCUMENTATION(
            "practice", "3. Hands-on Practice", 17,
            "QA Manual Testing — Test Documentation",
            "What to document before and during testing so your work is reviewable and reusable.",
            "https://youtu.be/OXUH4bDMXs0", "VIDEO", "OXUH4bDMXs0", "OXUH4bDMXs0"),
    L09_BUG_REPORTING(
            "practice", "3. Hands-on Practice", 18,
            "How to Report Bugs Professionally",
            "Severity, priority, steps to reproduce — write reports developers can act on.",
            "https://youtu.be/F7W0N8ABt6Y", "VIDEO", "F7W0N8ABt6Y", "F7W0N8ABt6Y"),
    L10_BUG_LIFE_CYCLE(
            "practice", "3. Hands-on Practice", 19,
            "Bug Lifecycle & Retest Flow",
            "Follow a defect from Open → In Progress → Ready for Retest → Closed.",
            "https://youtube.com/playlist?list=PLwbMf8x0S9vBcE3i5qtf0BrqXS9OZ1LXR", "PLAYLIST",
            null, "F7W0N8ABt6Y"),

    // ── 4. Using AI TestPro ───────────────────────────────────────────────
    L11_APP_TOUR(
            "app", "4. Using AI TestPro", 20,
            "AI TestPro App Tour (Guided Notes)",
            "Walk the sidebar: Projects → Test Cases → Track Bugs → Reports. Open each area after watching adjacent lessons.",
            "https://youtu.be/kDLTBX56Jsk", "GUIDE", "kDLTBX56Jsk", "kDLTBX56Jsk"),
    L12_CREATE_CASES(
            "app", "4. Using AI TestPro", 21,
            "Create & Save Test Cases in AI TestPro",
            "Practice: create a project, add cases, set execution status (Pass/Fail/Blocked/Not Run).",
            "https://youtu.be/jydYq7oAtD8", "GUIDE", "jydYq7oAtD8", "jydYq7oAtD8"),
    L13_TRACK_BUGS(
            "app", "4. Using AI TestPro", 22,
            "Log Bugs from Failed Tests",
            "When a case fails, log a bug ticket with severity/priority and assign people — then retest.",
            "https://youtu.be/F7W0N8ABt6Y", "GUIDE", "F7W0N8ABt6Y", "F7W0N8ABt6Y"),
    L14_REPORTS(
            "app", "4. Using AI TestPro", 23,
            "Read Reports & Analytics",
            "Use Overview KPIs, date Search filters, and drill into Failed / Open Bugs for real MySQL data.",
            "https://youtube.com/playlist?list=PLL34mf651faM_nn8uKlnwbQPw5zSh_F84", "GUIDE",
            null, "GESbqV9A7Ak"),

    // ── 5. Intermediate → Expert ──────────────────────────────────────────
    L15_ADVANCED_PLAYLIST(
            "expert", "5. Intermediate → Expert", 24,
            "Advanced Testing Playlist",
            "Deeper techniques for experienced testers — strategy, design techniques, and quality gates.",
            "https://youtube.com/playlist?list=PL8VbCbavWfeG_QP9yIylsXOCb8CJunKU_", "PLAYLIST",
            null, "Wq32xCWr_F4"),
    L16_STRATEGY_DEEP_DIVE(
            "expert", "5. Intermediate → Expert", 25,
            "Test Strategy Deep Dive (Playlist)",
            "Revisit advanced playlist topics with a senior mindset: risk, coverage, and quality gates.",
            "https://youtube.com/playlist?list=PL8VbCbavWfeG_QP9yIylsXOCb8CJunKU_", "PLAYLIST",
            null, "jydYq7oAtD8"),
    L17_REGRESSION_MASTERY(
            "expert", "5. Intermediate → Expert", 26,
            "Regression & Release Confidence",
            "Strengthen regression thinking and release readiness using this focused playlist.",
            "https://youtube.com/playlist?list=PLwbMf8x0S9vBcE3i5qtf0BrqXS9OZ1LXR", "PLAYLIST",
            null, "F7W0N8ABt6Y"),
    L28_SELENIUM_INTRO(
            "expert", "5. Intermediate → Expert", 27,
            "Selenium Full Course (Automation Intro)",
            "When you are ready for automation: WebDriver basics, locators, and writing your first scripts.",
            "https://youtu.be/FRn5J31eAMw", "VIDEO", "FRn5J31eAMw", "FRn5J31eAMw"),
    L18_CAREER_BOOTCAMP(
            "expert", "5. Intermediate → Expert", 28,
            "Interview & Job-Ready Review (Bootcamp)",
            "Replay the full bootcamp as interview prep — explain each concept out loud like a senior tester.",
            "https://youtube.com/playlist?list=PLL34mf651faM_nn8uKlnwbQPw5zSh_F84", "PLAYLIST",
            null, "dO9hKr-jx8M");

    private final String levelKey;
    private final String levelTitle;
    private final int order;
    private final String title;
    private final String description;
    private final String url;
    private final String kind;
    private final String youtubeVideoId;
    /** Always set — used for YouTube cover art even when the lesson opens a playlist. */
    private final String thumbnailVideoId;

    LearnCatalog(
            String levelKey,
            String levelTitle,
            int order,
            String title,
            String description,
            String url,
            String kind,
            String youtubeVideoId,
            String thumbnailVideoId
    ) {
        this.levelKey = levelKey;
        this.levelTitle = levelTitle;
        this.order = order;
        this.title = title;
        this.description = description;
        this.url = url;
        this.kind = kind;
        this.youtubeVideoId = youtubeVideoId;
        this.thumbnailVideoId = thumbnailVideoId;
    }

    public String getKey() {
        return name();
    }

    public String getLevelKey() {
        return levelKey;
    }

    public String getLevelTitle() {
        return levelTitle;
    }

    public int getOrder() {
        return order;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getUrl() {
        return url;
    }

    public String getKind() {
        return kind;
    }

    public String getYoutubeVideoId() {
        return youtubeVideoId;
    }

    public String getThumbnailVideoId() {
        return thumbnailVideoId;
    }

    public String getThumbnailUrl() {
        String id = thumbnailVideoId != null && !thumbnailVideoId.isBlank()
                ? thumbnailVideoId
                : youtubeVideoId;
        if (id == null || id.isBlank()) {
            return null;
        }
        return "https://img.youtube.com/vi/" + id + "/hqdefault.jpg";
    }

    public static Optional<LearnCatalog> findByKey(String key) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values()).filter(l -> l.name().equalsIgnoreCase(key.trim())).findFirst();
    }

    public static List<LearnCatalog> allOrdered() {
        return Arrays.stream(values()).sorted((a, b) -> Integer.compare(a.order, b.order)).toList();
    }
}
