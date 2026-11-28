package com.aitestpro.desktop.ui.components;

import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Container;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.util.WeakHashMap;

/**
 * Fixes nested JScrollPane wheel conflicts so the parent page scrolls with
 * mouse wheel / touchpad when the cursor is over tables, text areas, lists, etc.
 */
public final class NestedScrollFix {

    private static final WeakHashMap<JScrollPane, Boolean> INSTALLED = new WeakHashMap<>();
    private static boolean awtListenerInstalled;

    private NestedScrollFix() {
    }

    public static void install(JScrollPane parentScroll) {
        if (parentScroll == null) {
            return;
        }
        INSTALLED.put(parentScroll, Boolean.TRUE);

        JScrollBar vertical = parentScroll.getVerticalScrollBar();
        if (vertical != null) {
            vertical.setUnitIncrement(28);
            vertical.setBlockIncrement(112);
        }
        JScrollBar horizontal = parentScroll.getHorizontalScrollBar();
        if (horizontal != null) {
            horizontal.setUnitIncrement(28);
            horizontal.setBlockIncrement(112);
        }
        parentScroll.setWheelScrollingEnabled(true);

        Component view = parentScroll.getViewport().getView();
        if (view != null) {
            installRecursive(parentScroll, view);
        }
        ensureAwtListener();
    }

    private static void ensureAwtListener() {
        if (awtListenerInstalled) {
            return;
        }
        awtListenerInstalled = true;
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (!(event instanceof MouseWheelEvent wheel)) {
                return;
            }
            if (wheel.isConsumed()) {
                return;
            }
            Component source = wheel.getComponent();
            if (source == null) {
                return;
            }
            JScrollPane parent = findInstalledAncestor(source);
            if (parent == null) {
                return;
            }
            // Let nested scroll panes that still have room handle themselves via their listeners.
            JScrollPane nested = findNestedScrollPane(source, parent);
            if (nested != null && canScrollFurther(nested, wheel)) {
                return;
            }
            if (wheel.isShiftDown()) {
                scrollHorizontal(parent, wheel);
            } else {
                scrollVertical(parent, wheel);
            }
            wheel.consume();
        }, AWTEvent.MOUSE_WHEEL_EVENT_MASK);
    }

    private static JScrollPane findInstalledAncestor(Component component) {
        for (Component c = component; c != null; c = c.getParent()) {
            if (c instanceof JScrollPane scroll && INSTALLED.containsKey(scroll)) {
                return scroll;
            }
        }
        return null;
    }

    private static JScrollPane findNestedScrollPane(Component component, JScrollPane parent) {
        for (Component c = component; c != null && c != parent; c = c.getParent()) {
            if (c instanceof JScrollPane scroll && scroll != parent) {
                return scroll;
            }
        }
        return null;
    }

    private static boolean canScrollFurther(JScrollPane scroll, MouseWheelEvent wheel) {
        if (wheel.isShiftDown()) {
            JScrollBar bar = scroll.getHorizontalScrollBar();
            return canMove(bar, wheel.getWheelRotation() < 0);
        }
        JScrollBar bar = scroll.getVerticalScrollBar();
        return canMove(bar, wheel.getWheelRotation() < 0);
    }

    private static boolean canMove(JScrollBar bar, boolean scrollingUp) {
        if (bar == null || !bar.isVisible() || bar.getMaximum() <= bar.getVisibleAmount()) {
            return false;
        }
        int value = bar.getValue();
        int max = Math.max(0, bar.getMaximum() - bar.getVisibleAmount());
        return scrollingUp ? value > 0 : value < max;
    }

    private static void installRecursive(JScrollPane parent, Component component) {
        if (component instanceof JScrollPane child && child != parent) {
            child.setWheelScrollingEnabled(false);
            for (MouseWheelListener existing : child.getMouseWheelListeners()) {
                child.removeMouseWheelListener(existing);
            }
            MouseWheelListener listener = e -> handleNestedWheel(parent, child, e);
            child.addMouseWheelListener(listener);
            Component nestedView = child.getViewport().getView();
            if (nestedView != null) {
                // Avoid stacking duplicate listeners on reinstall.
                for (MouseWheelListener existing : nestedView.getMouseWheelListeners()) {
                    if (existing.getClass().getName().contains("NestedScrollFix")) {
                        nestedView.removeMouseWheelListener(existing);
                    }
                }
                nestedView.addMouseWheelListener(listener);
            }
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                installRecursive(parent, child);
            }
        }
    }

    private static void handleNestedWheel(JScrollPane parent, JScrollPane child, MouseWheelEvent e) {
        if (e.isConsumed()) {
            return;
        }
        if (e.isShiftDown()) {
            if (canMove(child.getHorizontalScrollBar(), e.getWheelRotation() < 0)) {
                scrollHorizontal(child, e);
            } else {
                scrollHorizontal(parent, e);
            }
            e.consume();
            return;
        }

        if (canMove(child.getVerticalScrollBar(), e.getWheelRotation() < 0)) {
            scrollVertical(child, e);
            e.consume();
            return;
        }

        scrollVertical(parent, e);
        e.consume();
    }

    private static void scrollVertical(JScrollPane scroll, MouseWheelEvent e) {
        JScrollBar bar = scroll.getVerticalScrollBar();
        if (bar == null || !bar.isVisible()) {
            scrollHorizontal(scroll, e);
            return;
        }
        int delta = units(e) * Math.max(20, bar.getUnitIncrement(e.getWheelRotation()));
        bar.setValue(bar.getValue() + delta);
    }

    private static void scrollHorizontal(JScrollPane scroll, MouseWheelEvent e) {
        JScrollBar bar = scroll.getHorizontalScrollBar();
        if (bar == null) {
            return;
        }
        int delta = units(e) * Math.max(20, bar.getUnitIncrement(e.getWheelRotation()));
        bar.setValue(bar.getValue() + delta);
    }

    private static int units(MouseWheelEvent e) {
        if (e.getScrollType() == MouseWheelEvent.WHEEL_UNIT_SCROLL) {
            return e.getUnitsToScroll();
        }
        return e.getWheelRotation() * 3;
    }

    /** Re-bind after dynamic UI changes under an already-installed parent scroll. */
    public static void refresh(JScrollPane parentScroll) {
        if (parentScroll == null) {
            return;
        }
        Component view = parentScroll.getViewport().getView();
        if (view != null) {
            SwingUtilities.invokeLater(() -> installRecursive(parentScroll, view));
        }
    }

    public static Point viewportPosition(JScrollPane scroll) {
        return scroll == null || scroll.getViewport() == null
                ? new Point()
                : scroll.getViewport().getViewPosition();
    }
}
