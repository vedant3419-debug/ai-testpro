package com.aitestpro.desktop.ui.components;

/**
 * Helpers for readable display of long website URLs in Swing result windows.
 */
public final class UrlDisplayHelper {

    private UrlDisplayHelper() {
    }

    /**
     * Shortens a URL for summary display without stretching layouts.
     * Keeps scheme+host and a short path/query hint.
     */
    public static String shorten(String url, int maxLength) {
        if (url == null || url.isBlank()) {
            return "—";
        }
        String trimmed = url.trim();
        if (maxLength < 20) {
            maxLength = 20;
        }
        if (trimmed.length() <= maxLength) {
            return trimmed;
        }

        int schemeEnd = trimmed.indexOf("://");
        int hostStart = schemeEnd >= 0 ? schemeEnd + 3 : 0;
        int pathStart = trimmed.indexOf('/', hostStart);
        if (pathStart < 0) {
            pathStart = trimmed.indexOf('?', hostStart);
        }
        if (pathStart < 0) {
            pathStart = trimmed.length();
        }

        String head = trimmed.substring(0, Math.min(pathStart, maxLength - 3));
        String tail = trimmed.substring(Math.max(pathStart, trimmed.length() - 18));
        String candidate = head + "…" + tail;
        if (candidate.length() <= maxLength) {
            return candidate;
        }
        return trimmed.substring(0, maxLength - 1) + "…";
    }
}
