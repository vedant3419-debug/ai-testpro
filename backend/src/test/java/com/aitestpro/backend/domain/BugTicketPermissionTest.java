package com.aitestpro.backend.domain;

import com.aitestpro.backend.domain.enums.BugPriority;
import com.aitestpro.backend.domain.enums.BugSeverity;
import com.aitestpro.backend.domain.enums.UserRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Reporter is sticky: reassignment does not change reportedBy / edit ownership.
 */
class BugTicketPermissionTest {

    @Test
    void reportedByStaysOriginalReporterAfterDeveloperAssignment() {
        User reporter = new User("tester", "t@example.com", "hash", "Tester", UserRole.QA_TESTER);
        User developer = new User("dev", "d@example.com", "hash", "Dev", UserRole.DEVELOPER);
        Project project = new Project("Shop", "demo", null, reporter);
        TestCase testCase = new TestCase(
                project, null, "Login", null, "1. Open\n2. Submit", "Dashboard",
                com.aitestpro.backend.domain.enums.TestCaseType.POSITIVE,
                com.aitestpro.backend.domain.enums.RequirementPriority.MEDIUM,
                reporter
        );

        Bug bug = new Bug(
                project,
                null,
                testCase,
                null,
                "Login fails",
                "details",
                testCase.getSteps(),
                testCase.getExpectedResult(),
                "500 error",
                BugSeverity.HIGH,
                BugPriority.P2,
                null,
                reporter
        );
        bug.assignPublicId("BUG-000042");
        bug.setAssignedDeveloper(developer);

        assertNotNull(bug.getReportedBy());
        assertEquals(reporter.getUsername(), bug.getReportedBy().getUsername());
        assertNotEquals(developer.getUsername(), bug.getReportedBy().getUsername());
        assertEquals(developer.getUsername(), bug.getAssignedDeveloper().getUsername());
        assertEquals(testCase, bug.getTestCase());
    }
}
