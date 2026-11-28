package com.aitestpro.desktop.ui.connect;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Built-in Connect apps — opens real product URLs in the system browser.
 */
public final class ConnectAppCatalog {

    public record AppTile(
            String id,
            String name,
            String subtitle,
            String url,
            Color accent,
            String glyph
    ) {
    }

    private ConnectAppCatalog() {
    }

    public static List<AppTile> defaults() {
        List<AppTile> apps = new ArrayList<>();
        apps.add(new AppTile("gmail", "Gmail", "Google mail",
                "https://mail.google.com", new Color(234, 67, 53), "M"));
        apps.add(new AppTile("meet", "Google Meet", "Video meetings",
                "https://meet.google.com", new Color(0, 150, 136), "▶"));
        apps.add(new AppTile("teams", "Microsoft Teams", "Chat & calls",
                "https://teams.microsoft.com", new Color(98, 100, 167), "T"));
        apps.add(new AppTile("m365", "Microsoft 365", "Office apps hub",
                "https://www.office.com", new Color(235, 100, 36), "365"));
        apps.add(new AppTile("excel", "Excel", "Spreadsheets",
                "https://www.office.com/launch/excel", new Color(33, 115, 70), "X"));
        apps.add(new AppTile("outlook", "Outlook", "Email & calendar",
                "https://outlook.office.com", new Color(0, 120, 212), "O"));
        apps.add(new AppTile("drive", "Google Drive", "Files & folders",
                "https://drive.google.com", new Color(66, 133, 244), "D"));
        apps.add(new AppTile("calendar", "Google Calendar", "Schedule",
                "https://calendar.google.com", new Color(66, 133, 244), "C"));
        return apps;
    }
}
