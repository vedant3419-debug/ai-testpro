package com.aitestpro.backend.dto.preference;

import com.aitestpro.backend.domain.UserPreference;
import com.aitestpro.backend.domain.enums.ThemePreference;

public class UserPreferenceResponse {

    private final ThemePreference theme;
    private final String defaultBrowser;

    public UserPreferenceResponse(ThemePreference theme, String defaultBrowser) {
        this.theme = theme;
        this.defaultBrowser = defaultBrowser;
    }

    public static UserPreferenceResponse from(UserPreference preference) {
        return new UserPreferenceResponse(preference.getTheme(), preference.getDefaultBrowser());
    }

    public static UserPreferenceResponse defaults() {
        return new UserPreferenceResponse(ThemePreference.SYSTEM, null);
    }

    public ThemePreference getTheme() {
        return theme;
    }

    public String getDefaultBrowser() {
        return defaultBrowser;
    }
}
