package com.aitestpro.backend.dto.preference;

import com.aitestpro.backend.domain.enums.ThemePreference;
import jakarta.validation.constraints.Size;

public class UpdatePreferenceRequest {

    private ThemePreference theme;

    @Size(max = 40)
    private String defaultBrowser;

    public ThemePreference getTheme() {
        return theme;
    }

    public void setTheme(ThemePreference theme) {
        this.theme = theme;
    }

    public String getDefaultBrowser() {
        return defaultBrowser;
    }

    public void setDefaultBrowser(String defaultBrowser) {
        this.defaultBrowser = defaultBrowser;
    }
}
