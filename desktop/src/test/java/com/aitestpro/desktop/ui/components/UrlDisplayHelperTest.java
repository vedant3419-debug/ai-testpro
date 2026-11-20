package com.aitestpro.desktop.ui.components;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UrlDisplayHelperTest {

    @Test
    void shortUrlsAreUnchanged() {
        String url = "https://www.lufthansa.com/";
        assertEquals(url, UrlDisplayHelper.shorten(url, 72));
    }

    @Test
    void longTrackingUrlsAreShortened() {
        String url = "https://www.lufthansa.com/in/en/homepage"
                + "?gad_source=1&gad_campaignid=998877&gclid="
                + "X".repeat(400);
        String shortUrl = UrlDisplayHelper.shorten(url, 72);
        assertTrue(shortUrl.length() <= 72, shortUrl);
        assertTrue(shortUrl.contains("…"), shortUrl);
        assertTrue(shortUrl.startsWith("https://www.lufthansa.com"), shortUrl);
    }

    @Test
    void blankBecomesDash() {
        assertEquals("—", UrlDisplayHelper.shorten("  ", 72));
        assertEquals("—", UrlDisplayHelper.shorten(null, 72));
    }
}
