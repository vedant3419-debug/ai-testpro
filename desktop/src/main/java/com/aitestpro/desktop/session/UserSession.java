package com.aitestpro.desktop.session;

import java.util.prefs.Preferences;

/**
 * In-memory session for the signed-in Swing user (Bearer token + profile).
 * Optionally persists so a valid launch can skip Log In after the splash.
 */
public final class UserSession {

    private static final Preferences PREFS = Preferences.userRoot().node("com/aitestpro/desktop/session");
    private static final String KEY_TOKEN = "token";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_FULL_NAME = "fullName";
    private static final String KEY_ROLE = "role";

    private static String token;
    private static Long userId;
    private static String username;
    private static String email;
    private static String fullName;
    private static String role;

    private UserSession() {
    }

    public static void set(
            String authToken,
            Long id,
            String user,
            String mail,
            String name,
            String userRole
    ) {
        token = authToken;
        userId = id;
        username = user;
        email = mail;
        fullName = name;
        role = userRole;
        persist();
    }

    public static void clear() {
        token = null;
        userId = null;
        username = null;
        email = null;
        fullName = null;
        role = null;
        clearPersisted();
    }

    /** Loads a previously saved session into memory (does not validate with the server). */
    public static boolean restorePersisted() {
        String savedToken = PREFS.get(KEY_TOKEN, "");
        long savedId = PREFS.getLong(KEY_USER_ID, -1L);
        if (savedToken == null || savedToken.isBlank() || savedId <= 0) {
            return false;
        }
        token = savedToken;
        userId = savedId;
        username = PREFS.get(KEY_USERNAME, "");
        email = PREFS.get(KEY_EMAIL, "");
        fullName = PREFS.get(KEY_FULL_NAME, "");
        role = PREFS.get(KEY_ROLE, "");
        return isSignedIn();
    }

    private static void persist() {
        if (!isSignedIn()) {
            clearPersisted();
            return;
        }
        PREFS.put(KEY_TOKEN, token);
        PREFS.putLong(KEY_USER_ID, userId);
        PREFS.put(KEY_USERNAME, username == null ? "" : username);
        PREFS.put(KEY_EMAIL, email == null ? "" : email);
        PREFS.put(KEY_FULL_NAME, fullName == null ? "" : fullName);
        PREFS.put(KEY_ROLE, role == null ? "" : role);
    }

    private static void clearPersisted() {
        PREFS.remove(KEY_TOKEN);
        PREFS.remove(KEY_USER_ID);
        PREFS.remove(KEY_USERNAME);
        PREFS.remove(KEY_EMAIL);
        PREFS.remove(KEY_FULL_NAME);
        PREFS.remove(KEY_ROLE);
    }

    public static boolean isSignedIn() {
        return token != null && !token.isBlank() && userId != null;
    }

    public static String getToken() {
        return token;
    }

    public static Long getUserId() {
        return userId;
    }

    public static String getUsername() {
        return username;
    }

    public static String getEmail() {
        return email;
    }

    public static String getFullName() {
        return fullName;
    }

    public static String getRole() {
        return role;
    }

    public static boolean isDeveloper() {
        return role != null && "DEVELOPER".equalsIgnoreCase(role.trim());
    }

    public static boolean isAdmin() {
        return role != null && "ADMIN".equalsIgnoreCase(role.trim());
    }

    public static boolean isTester() {
        if (role == null || role.isBlank()) {
            return true;
        }
        String r = role.trim();
        return "QA_TESTER".equalsIgnoreCase(r) || "ADMIN".equalsIgnoreCase(r);
    }

    public static String getRoleLabel() {
        if (isDeveloper()) {
            return "Developer";
        }
        if (role != null && "ADMIN".equalsIgnoreCase(role.trim())) {
            return "Admin";
        }
        return "Tester";
    }
}
