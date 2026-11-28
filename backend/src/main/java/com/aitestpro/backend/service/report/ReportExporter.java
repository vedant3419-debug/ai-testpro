package com.aitestpro.backend.service.report;

public interface ReportExporter {

    /**
     * @return exported bytes (e.g. PDF)
     */
    byte[] export(RunReportDocument document);

    String contentType();

    String fileExtension();
}
