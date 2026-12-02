package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.ui.navigation.AppScreen;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Lightweight painted icons (no external assets) for nav and KPI cards.
 */
public final class AppIcons {

    public enum Kind {
        DASHBOARD, PROJECTS, IDEAS, CASES, BUGS, ANALYTICS, LEARN, REPORTS,
        CONNECT, SETTINGS, REQUIREMENTS, PASSED, FAILED, SKIPPED, DEFECTS,
        COLLAPSE, EXPAND, SEARCH, REFRESH
    }

    private AppIcons() {
    }

    public static Icon of(Kind kind) {
        return of(kind, 16, AppColors.SIDEBAR_TEXT);
    }

    public static Icon of(Kind kind, int size, Color color) {
        return new PaintedIcon(kind, size, color);
    }

    public static Icon forScreen(AppScreen screen) {
        return of(switch (screen) {
            case DASHBOARD -> Kind.DASHBOARD;
            case PROJECTS, PROJECT_WORKSPACE -> Kind.PROJECTS;
            case TEST_CASES -> Kind.IDEAS;
            case SAVED_TEST_CASES, TEST_RUNS -> Kind.CASES;
            case TRACK_BUGS -> Kind.BUGS;
            case REPORTS_ANALYTICS -> Kind.ANALYTICS;
            case LEARN -> Kind.LEARN;
            case REPORTS -> Kind.REPORTS;
            case CONNECT -> Kind.CONNECT;
            case USER_LOGINS -> Kind.SETTINGS;
            case SETTINGS -> Kind.SETTINGS;
        }, 16, AppColors.SIDEBAR_TEXT);
    }

    public static Icon forScreenActive(AppScreen screen) {
        return of(switch (screen) {
            case DASHBOARD -> Kind.DASHBOARD;
            case PROJECTS, PROJECT_WORKSPACE -> Kind.PROJECTS;
            case TEST_CASES -> Kind.IDEAS;
            case SAVED_TEST_CASES, TEST_RUNS -> Kind.CASES;
            case TRACK_BUGS -> Kind.BUGS;
            case REPORTS_ANALYTICS -> Kind.ANALYTICS;
            case LEARN -> Kind.LEARN;
            case REPORTS -> Kind.REPORTS;
            case CONNECT -> Kind.CONNECT;
            case USER_LOGINS -> Kind.SETTINGS;
            case SETTINGS -> Kind.SETTINGS;
        }, 16, Color.WHITE);
    }

    private record PaintedIcon(Kind kind, int size, Color color) implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color == null ? AppColors.TEXT_SECONDARY : color);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int s = size;
            switch (kind) {
                case DASHBOARD -> {
                    g2.drawRect(x + 2, y + 2, 5, 5);
                    g2.drawRect(x + 9, y + 2, 5, 5);
                    g2.drawRect(x + 2, y + 9, 5, 5);
                    g2.drawRect(x + 9, y + 9, 5, 5);
                }
                case PROJECTS -> g2.drawRoundRect(x + 2, y + 3, s - 4, s - 6, 3, 3);
                case IDEAS -> {
                    g2.drawOval(x + 3, y + 2, 10, 10);
                    g2.drawLine(x + 8, y + 12, x + 8, y + 14);
                }
                case CASES -> {
                    g2.drawRect(x + 3, y + 2, 10, 12);
                    g2.drawLine(x + 5, y + 5, x + 11, y + 5);
                    g2.drawLine(x + 5, y + 8, x + 11, y + 8);
                }
                case BUGS -> {
                    g2.drawOval(x + 4, y + 4, 8, 8);
                    g2.drawLine(x + 2, y + 8, x + 4, y + 8);
                    g2.drawLine(x + 12, y + 8, x + 14, y + 8);
                }
                case ANALYTICS -> {
                    g2.drawLine(x + 3, y + 13, x + 3, y + 7);
                    g2.drawLine(x + 7, y + 13, x + 7, y + 4);
                    g2.drawLine(x + 11, y + 13, x + 11, y + 9);
                }
                case LEARN -> {
                    g2.drawOval(x + 2, y + 3, 12, 10);
                    g2.drawLine(x + 8, y + 3, x + 8, y + 13);
                }
                case REPORTS -> {
                    g2.drawRect(x + 3, y + 2, 10, 12);
                    g2.drawLine(x + 5, y + 6, x + 11, y + 6);
                    g2.drawLine(x + 5, y + 9, x + 9, y + 9);
                }
                case CONNECT -> g2.drawOval(x + 3, y + 3, 10, 10);
                case SETTINGS -> {
                    g2.drawOval(x + 5, y + 5, 6, 6);
                    g2.drawOval(x + 2, y + 2, 12, 12);
                }
                case REQUIREMENTS -> {
                    g2.drawRect(x + 3, y + 2, 10, 12);
                    g2.drawLine(x + 5, y + 5, x + 8, y + 8);
                    g2.drawLine(x + 8, y + 8, x + 12, y + 4);
                }
                case PASSED -> {
                    g2.drawOval(x + 2, y + 2, 12, 12);
                    g2.drawLine(x + 5, y + 8, x + 7, y + 10);
                    g2.drawLine(x + 7, y + 10, x + 11, y + 5);
                }
                case FAILED -> {
                    g2.drawOval(x + 2, y + 2, 12, 12);
                    g2.drawLine(x + 5, y + 5, x + 11, y + 11);
                    g2.drawLine(x + 11, y + 5, x + 5, y + 11);
                }
                case SKIPPED -> {
                    g2.drawOval(x + 2, y + 2, 12, 12);
                    g2.fillRect(x + 6, y + 5, 2, 6);
                    g2.fillRect(x + 9, y + 5, 2, 6);
                }
                case DEFECTS -> {
                    g2.drawOval(x + 3, y + 3, 10, 10);
                    g2.fillOval(x + 7, y + 6, 2, 2);
                    g2.drawLine(x + 8, y + 9, x + 8, y + 11);
                }
                case COLLAPSE -> {
                    g2.drawLine(x + 10, y + 4, x + 6, y + 8);
                    g2.drawLine(x + 6, y + 8, x + 10, y + 12);
                }
                case EXPAND -> {
                    g2.drawLine(x + 6, y + 4, x + 10, y + 8);
                    g2.drawLine(x + 10, y + 8, x + 6, y + 12);
                }
                case SEARCH -> g2.drawOval(x + 3, y + 3, 8, 8);
                case REFRESH -> g2.drawArc(x + 3, y + 3, 10, 10, 40, 260);
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }
}
