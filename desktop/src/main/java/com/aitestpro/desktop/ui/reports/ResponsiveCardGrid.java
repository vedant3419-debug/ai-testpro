package com.aitestpro.desktop.ui.reports;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.util.ArrayList;
import java.util.List;

/**
 * CSS-grid-like panel: equal-width columns, equal row heights, responsive column count.
 * Large ≥ {@code wideBreakpoint}: 3 cols; medium ≥ {@code midBreakpoint}: 2 cols; else 1 col.
 */
public final class ResponsiveCardGrid extends javax.swing.JPanel {

    private final ResponsiveGridLayout layout;

    public ResponsiveCardGrid() {
        this(24, 28, 900, 560);
    }

    public ResponsiveCardGrid(int hgap, int vgap, int wideBreakpoint, int midBreakpoint) {
        layout = new ResponsiveGridLayout(hgap, vgap, wideBreakpoint, midBreakpoint);
        setLayout(layout);
        setOpaque(false);
    }

    public void setGaps(int hgap, int vgap) {
        layout.hgap = Math.max(0, hgap);
        layout.vgap = Math.max(0, vgap);
        revalidate();
    }

    @Override
    public Dimension getMaximumSize() {
        Dimension pref = getPreferredSize();
        return new Dimension(Integer.MAX_VALUE, pref.height);
    }

    private static final class ResponsiveGridLayout implements LayoutManager2 {
        int hgap;
        int vgap;
        final int wideBreakpoint;
        final int midBreakpoint;

        ResponsiveGridLayout(int hgap, int vgap, int wideBreakpoint, int midBreakpoint) {
            this.hgap = hgap;
            this.vgap = vgap;
            this.wideBreakpoint = wideBreakpoint;
            this.midBreakpoint = midBreakpoint;
        }

        @Override
        public void addLayoutComponent(String name, Component comp) {
        }

        @Override
        public void addLayoutComponent(Component comp, Object constraints) {
        }

        @Override
        public void removeLayoutComponent(Component comp) {
        }

        @Override
        public float getLayoutAlignmentX(Container target) {
            return 0f;
        }

        @Override
        public float getLayoutAlignmentY(Container target) {
            return 0f;
        }

        @Override
        public void invalidateLayout(Container target) {
        }

        @Override
        public Dimension maximumLayoutSize(Container target) {
            return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            return measure(parent, true);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return measure(parent, false);
        }

        @Override
        public void layoutContainer(Container parent) {
            synchronized (parent.getTreeLock()) {
                List<Component> kids = visibleChildren(parent);
                if (kids.isEmpty()) {
                    return;
                }
                Insets insets = parent.getInsets();
                int width = Math.max(0, parent.getWidth() - insets.left - insets.right);
                int cols = columnsFor(width);
                int rows = (kids.size() + cols - 1) / cols;
                int cellW = cols == 0 ? 0 : Math.max(1, (width - hgap * (cols - 1)) / cols);

                int[] rowHeights = new int[rows];
                for (int i = 0; i < kids.size(); i++) {
                    int r = i / cols;
                    Dimension d = kids.get(i).getPreferredSize();
                    rowHeights[r] = Math.max(rowHeights[r], d.height);
                }

                int y = insets.top;
                for (int r = 0; r < rows; r++) {
                    int x = insets.left;
                    for (int c = 0; c < cols; c++) {
                        int idx = r * cols + c;
                        if (idx >= kids.size()) {
                            break;
                        }
                        kids.get(idx).setBounds(x, y, cellW, rowHeights[r]);
                        x += cellW + hgap;
                    }
                    y += rowHeights[r] + vgap;
                }
            }
        }

        private Dimension measure(Container parent, boolean preferred) {
            synchronized (parent.getTreeLock()) {
                List<Component> kids = visibleChildren(parent);
                Insets insets = parent.getInsets();
                int avail = parent.getWidth();
                if (avail <= 0 && parent.getParent() != null) {
                    avail = parent.getParent().getWidth();
                }
                if (avail <= 0) {
                    avail = preferred ? 960 : 280;
                }
                int inner = Math.max(0, avail - insets.left - insets.right);
                int cols = columnsFor(inner);
                if (kids.isEmpty()) {
                    return new Dimension(insets.left + insets.right, insets.top + insets.bottom);
                }
                int rows = (kids.size() + cols - 1) / cols;
                int maxCellW = 0;
                int[] rowHeights = new int[rows];
                for (int i = 0; i < kids.size(); i++) {
                    Dimension d = preferred ? kids.get(i).getPreferredSize() : kids.get(i).getMinimumSize();
                    maxCellW = Math.max(maxCellW, d.width);
                    rowHeights[i / cols] = Math.max(rowHeights[i / cols], d.height);
                }
                int totalH = 0;
                for (int h : rowHeights) {
                    totalH += h;
                }
                totalH += vgap * Math.max(0, rows - 1);
                int totalW = cols * maxCellW + hgap * Math.max(0, cols - 1);
                return new Dimension(
                        totalW + insets.left + insets.right,
                        totalH + insets.top + insets.bottom
                );
            }
        }

        private int columnsFor(int innerWidth) {
            if (innerWidth >= wideBreakpoint) {
                return 3;
            }
            if (innerWidth >= midBreakpoint) {
                return 2;
            }
            return 1;
        }

        private static List<Component> visibleChildren(Container parent) {
            List<Component> list = new ArrayList<>();
            for (Component c : parent.getComponents()) {
                if (c.isVisible()) {
                    list.add(c);
                }
            }
            return list;
        }
    }
}
