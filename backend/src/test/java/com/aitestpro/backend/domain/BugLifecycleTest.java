package com.aitestpro.backend.domain;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.domain.enums.BugPriority;
import com.aitestpro.backend.domain.enums.BugSeverity;
import com.aitestpro.backend.domain.enums.BugStatus;
import com.aitestpro.backend.domain.enums.ResultStatus;
import com.aitestpro.backend.domain.enums.UserRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BugLifecycleTest {

    @Test
    void passingRetestPathCanCloseAndReopen() {
        User user = new User("qa", "qa@example.com", "hash", "QA", UserRole.QA_TESTER);
        Project project = new Project("Shop", "demo", null, user);
        // Minimal stubs — Bug only needs project + result references for status methods.
        TestCase testCase = new TestCase(
                project, null, "Search toy car", null,
                "1. Search\n2. Observe", "Relevant results appear",
                com.aitestpro.backend.domain.enums.TestCaseType.POSITIVE,
                com.aitestpro.backend.domain.enums.RequirementPriority.MEDIUM,
                user
        );
        TestRun run = new TestRun(project, "Run 1", "1.0.0", user);
        TestRunResult result = new TestRunResult(run, testCase, 0);
        result.recordOutcome(ResultStatus.FAIL, "No results");

        Bug bug = new Bug(
                project, result, "Search returns nothing", "details",
                BugSeverity.HIGH, BugPriority.P2, "Chrome", user
        );
        bug.assignPublicId("BUG-0001");
        assertEquals(BugStatus.OPEN, bug.getStatus());
        assertEquals("BUG-0001", bug.getPublicId());
        assertEquals(BugPriority.P2, bug.getPriority());

        bug.markInProgress();
        bug.markReadyForRetest();
        assertEquals(BugStatus.READY_FOR_RETEST, bug.getStatus());
        bug.close();
        assertEquals(BugStatus.CLOSED, bug.getStatus());

        bug.reopen();
        assertEquals(BugStatus.OPEN, bug.getStatus());
    }

    @Test
    void closedBugRejectsDirectInProgressWithoutReopen() {
        User user = new User("qa2", "qa2@example.com", "hash", "QA", UserRole.QA_TESTER);
        Project project = new Project("Shop2", "demo", null, user);
        TestCase testCase = new TestCase(
                project, null, "Case", null, "steps", "expected",
                com.aitestpro.backend.domain.enums.TestCaseType.POSITIVE,
                com.aitestpro.backend.domain.enums.RequirementPriority.MEDIUM,
                user
        );
        TestRun run = new TestRun(project, "Run", "1.0.0", user);
        TestRunResult result = new TestRunResult(run, testCase, 0);
        result.recordOutcome(ResultStatus.FAIL, "bad");
        Bug bug = new Bug(
                project, result, "Title", "d",
                BugSeverity.MEDIUM, BugPriority.P3, null, user
        );
        bug.assignPublicId("BUG-0002");
        bug.close();
        assertThrows(BusinessException.class, bug::markInProgress);
    }

    @Test
    void publicIdUsesSixDigitPaddingGoingForward() {
        assertEquals("BUG-000001", com.aitestpro.backend.service.BugService.formatPublicId(1));
        assertEquals("BUG-000123", com.aitestpro.backend.service.BugService.formatPublicId(123));
        assertEquals("BUG-1000000", com.aitestpro.backend.service.BugService.formatPublicId(1_000_000));
    }

    @Test
    void markDuplicateLinksOriginalAndSetsStatus() {
        User user = new User("qaDup", "qadup@example.com", "hash", "QA", UserRole.QA_TESTER);
        Project project = new Project("DupShop", "demo", null, user);
        TestCase testCase = new TestCase(
                project, null, "Case", null, "steps", "expected",
                com.aitestpro.backend.domain.enums.TestCaseType.POSITIVE,
                com.aitestpro.backend.domain.enums.RequirementPriority.MEDIUM,
                user
        );
        TestRun run = new TestRun(project, "Run", "1.0.0", user);
        TestRunResult r1 = new TestRunResult(run, testCase, 0);
        r1.recordOutcome(ResultStatus.FAIL, "bad");
        TestRunResult r2 = new TestRunResult(run, testCase, 1);
        r2.recordOutcome(ResultStatus.FAIL, "same");

        Bug original = new Bug(
                project, r1, "Original defect", "d",
                BugSeverity.HIGH, BugPriority.P2, null, user
        );
        original.assignPublicId("BUG-000010");

        Bug duplicate = new Bug(
                project, r2, "Same defect again", "d",
                BugSeverity.HIGH, BugPriority.P2, null, user
        );
        duplicate.assignPublicId("BUG-000011");

        duplicate.markDuplicate(original);
        assertEquals(BugStatus.DUPLICATE, duplicate.getStatus());
        assertEquals(original, duplicate.getDuplicateOf());
        assertEquals("BUG-000010", duplicate.getDuplicateOf().getPublicId());

        assertThrows(BusinessException.class, () -> duplicate.markDuplicate(duplicate));
        assertThrows(BusinessException.class, () -> duplicate.markDuplicate(null));

        duplicate.reopen();
        assertEquals(BugStatus.OPEN, duplicate.getStatus());
        assertEquals(null, duplicate.getDuplicateOf());
    }

    @Test
    void applyTicketStatusRejectsDuplicateWithoutMarkDuplicateHelper() {
        User user = new User("qaDup2", "qadup2@example.com", "hash", "QA", UserRole.QA_TESTER);
        Project project = new Project("DupShop2", "demo", null, user);
        TestCase testCase = new TestCase(
                project, null, "Case", null, "steps", "expected",
                com.aitestpro.backend.domain.enums.TestCaseType.POSITIVE,
                com.aitestpro.backend.domain.enums.RequirementPriority.MEDIUM,
                user
        );
        TestRun run = new TestRun(project, "Run", "1.0.0", user);
        TestRunResult result = new TestRunResult(run, testCase, 0);
        result.recordOutcome(ResultStatus.FAIL, "bad");
        Bug bug = new Bug(
                project, result, "Title", "d",
                BugSeverity.MEDIUM, BugPriority.P3, null, user
        );
        bug.assignPublicId("BUG-000012");
        assertThrows(BusinessException.class, () -> bug.applyTicketStatus(BugStatus.DUPLICATE));
    }

    @Test
    void publicIdCannotBeReassigned() {
        User user = new User("qa3", "qa3@example.com", "hash", "QA", UserRole.QA_TESTER);
        Project project = new Project("Shop3", "demo", null, user);
        TestCase testCase = new TestCase(
                project, null, "Case", null, "steps", "expected",
                com.aitestpro.backend.domain.enums.TestCaseType.POSITIVE,
                com.aitestpro.backend.domain.enums.RequirementPriority.MEDIUM,
                user
        );
        TestRun run = new TestRun(project, "Run", "1.0.0", user);
        TestRunResult result = new TestRunResult(run, testCase, 0);
        result.recordOutcome(ResultStatus.FAIL, "bad");
        Bug bug = new Bug(
                project, result, "Title", "d",
                BugSeverity.LOW, BugPriority.P4, null, user
        );
        bug.assignPublicId("BUG-0003");
        assertThrows(BusinessException.class, () -> bug.assignPublicId("BUG-9999"));
        assertEquals("BUG-0003", bug.getPublicId());
    }
}
