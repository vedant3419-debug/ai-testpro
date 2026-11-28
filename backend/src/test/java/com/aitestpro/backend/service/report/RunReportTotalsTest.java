package com.aitestpro.backend.service.report;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RunReportTotalsTest {

    @Test
    void totalsSumAllStatusesIncludingEmptyRun() {
        RunReportTotals empty = RunReportTotals.of(0, 0, 0, 0, 0);
        assertEquals(0, empty.total());
        assertEquals(0, empty.pass());

        RunReportTotals mixed = RunReportTotals.of(3, 1, 1, 1, 2);
        assertEquals(8, mixed.total());
        assertEquals(3, mixed.pass());
        assertEquals(1, mixed.fail());
        assertEquals(1, mixed.blocked());
        assertEquals(1, mixed.skipped());
        assertEquals(2, mixed.notRun());
    }

    @Test
    void negativeInputsAreClampedToZero() {
        RunReportTotals totals = RunReportTotals.of(-1, 2, -3, -1, 4);
        assertEquals(0, totals.pass());
        assertEquals(2, totals.fail());
        assertEquals(0, totals.blocked());
        assertEquals(0, totals.skipped());
        assertEquals(4, totals.notRun());
        assertEquals(6, totals.total());
    }
}
