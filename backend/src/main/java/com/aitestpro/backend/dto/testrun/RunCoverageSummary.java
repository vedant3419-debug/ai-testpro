package com.aitestpro.backend.dto.testrun;

/**
 * Clickable coverage counts for a selected run.
 */
public record RunCoverageSummary(
        int requirementsWithNoLinkedCases,
        int linkedCasesStillToRun,
        int failures,
        int casesNotIncludedInRun
) {
}
