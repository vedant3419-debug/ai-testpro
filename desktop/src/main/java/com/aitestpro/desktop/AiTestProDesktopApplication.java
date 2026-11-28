package com.aitestpro.desktop;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.UserDto;
import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.ui.MainFrame;
import com.aitestpro.desktop.ui.auth.LoginFrame;
import com.aitestpro.desktop.ui.navigation.AppScreen;
import com.aitestpro.desktop.ui.splash.SplashFrame;
import com.aitestpro.desktop.ui.theme.ThemeManager;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Entry point for the AI TestPro Swing desktop client.
 * Shows a one-shot splash, then Log In / Sign Up — or the dashboard when a session is still valid.
 */
public final class AiTestProDesktopApplication {

    private static final String BACKEND_URL = "http://localhost:8080";

    private AiTestProDesktopApplication() {
    }

    public static void main(String[] args) {
        ThemeManager.installAtStartup();

        SwingUtilities.invokeLater(() -> {
            BackendApiClient apiClient = new BackendApiClient(BACKEND_URL);
            SplashFrame splash = new SplashFrame();

            AtomicBoolean splashDone = new AtomicBoolean(false);
            AtomicBoolean sessionChecked = new AtomicBoolean(false);
            AtomicBoolean sessionValid = new AtomicBoolean(false);

            Runnable finishIfReady = () -> {
                if (!splashDone.get() || !sessionChecked.get()) {
                    return;
                }
                splash.dispose();
                if (sessionValid.get() && UserSession.isSignedIn()) {
                    MainFrame main = new MainFrame(apiClient, AppScreen.DASHBOARD);
                    main.setVisible(true);
                } else {
                    LoginFrame login = new LoginFrame(apiClient);
                    login.setVisible(true);
                }
            };

            SwingWorker<Boolean, Void> sessionCheck = new SwingWorker<>() {
                @Override
                protected Boolean doInBackground() {
                    if (!UserSession.restorePersisted()) {
                        return false;
                    }
                    try {
                        UserDto me = apiClient.fetchCurrentUser();
                        UserSession.set(
                                UserSession.getToken(),
                                me.getId(),
                                me.getUsername(),
                                me.getEmail(),
                                me.getFullName(),
                                me.getRole()
                        );
                        return UserSession.isSignedIn();
                    } catch (Exception ex) {
                        UserSession.clear();
                        return false;
                    }
                }

                @Override
                protected void done() {
                    boolean ok = false;
                    try {
                        ok = Boolean.TRUE.equals(get());
                    } catch (Exception ignored) {
                        UserSession.clear();
                    }
                    sessionValid.set(ok);
                    sessionChecked.set(true);
                    finishIfReady.run();
                }
            };
            sessionCheck.execute();

            splash.showThen(() -> {
                splashDone.set(true);
                finishIfReady.run();
            });
        });
    }
}
