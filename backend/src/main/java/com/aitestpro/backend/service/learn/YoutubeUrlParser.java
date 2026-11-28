package com.aitestpro.backend.service.learn;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class YoutubeUrlParser {

    private static final Pattern WATCH = Pattern.compile("[?&]v=([a-zA-Z0-9_-]{6,})");
    private static final Pattern SHORT = Pattern.compile("youtu\\.be/([a-zA-Z0-9_-]{6,})");
    private static final Pattern EMBED = Pattern.compile("youtube\\.com/embed/([a-zA-Z0-9_-]{6,})");
    private static final Pattern SHORTS = Pattern.compile("youtube\\.com/shorts/([a-zA-Z0-9_-]{6,})");

    private YoutubeUrlParser() {
    }

    public static String extractVideoId(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String raw = url.trim();
        for (Pattern pattern : new Pattern[]{WATCH, SHORT, EMBED, SHORTS}) {
            Matcher m = pattern.matcher(raw);
            if (m.find()) {
                return m.group(1);
            }
        }
        return null;
    }
}
