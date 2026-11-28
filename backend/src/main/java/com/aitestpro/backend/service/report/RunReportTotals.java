package com.aitestpro.backend.service.report;

/**
 * Immutable totals calculated from saved run results (used by UI + PDF).
 */
public record RunReportTotals(int pass, int fail, int blocked, int skipped, int notRun) {

    public int total() {
        return pass + fail + blocked + skipped + notRun;
    }

    public static RunReportTotals of(int pass, int fail, int blocked, int skipped, int notRun) {
        return new RunReportTotals(
                Math.max(0, pass),
                Math.max(0, fail),
                Math.max(0, blocked),
                Math.max(0, skipped),
                Math.max(0, notRun)
        );
    }

    public static RunReportTotals of(int pass, int fail, int blocked, int notRun) {
        return of(pass, fail, blocked, 0, notRun);
    }
}
