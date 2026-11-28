package com.aitestpro.backend.dto.report;

/**
 * One chart data point. {@code percent} / {@code tooltip} are optional and used by Overview.
 */
public class ChartSliceResponse {

    private final String label;
    private final long value;
    private final Double percent;
    private final String tooltip;

    public ChartSliceResponse(String label, long value) {
        this(label, value, null, null);
    }

    public ChartSliceResponse(String label, long value, Double percent, String tooltip) {
        this.label = label;
        this.value = value;
        this.percent = percent;
        this.tooltip = tooltip;
    }

    public static ChartSliceResponse withShare(String label, long value, long total) {
        double pct = total <= 0 ? 0d : Math.round(value * 1000.0 / total) / 10.0;
        String tip = label + ": " + value + " (" + pct + "%)";
        return new ChartSliceResponse(label, value, pct, tip);
    }

    public String getLabel() {
        return label;
    }

    public long getValue() {
        return value;
    }

    public Double getPercent() {
        return percent;
    }

    public String getTooltip() {
        return tooltip;
    }
}
