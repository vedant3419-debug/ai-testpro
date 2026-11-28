package com.aitestpro.desktop.ui.learn;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Always shows a lecture cover: YouTube thumbnail when available, otherwise a branded card.
 */
public class LectureThumbnailPanel extends JPanel {

    private Image image;
    private String title = "Lecture";
    private String kind = "VIDEO";
    private String loadToken = "";
    private final AtomicInteger loadGeneration = new AtomicInteger();
    private Runnable onClick;

    public LectureThumbnailPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(640, 360));
        setMinimumSize(new Dimension(320, 180));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onClick != null) {
                    onClick.run();
                }
            }
        });
    }

    public void setOnClick(Runnable onClick) {
        this.onClick = onClick;
    }

    public void showLesson(String title, String kind, String thumbnailUrl, String thumbnailVideoId) {
        this.title = title == null || title.isBlank() ? "Lecture" : title;
        this.kind = kind == null ? "VIDEO" : kind;
        this.image = null;
        repaint();

        int gen = loadGeneration.incrementAndGet();
        String token = thumbnailVideoId == null ? "" : thumbnailVideoId;
        this.loadToken = token + "|" + (thumbnailUrl == null ? "" : thumbnailUrl);

        String[] urls = buildCandidateUrls(thumbnailUrl, thumbnailVideoId);
        if (urls.length == 0) {
            return;
        }

        SwingWorker<Image, Void> worker = new SwingWorker<>() {
            @Override
            protected Image doInBackground() {
                for (String url : urls) {
                    try {
                        Image loaded = ImageIO.read(new URL(url));
                        if (loaded != null && loaded.getWidth(null) > 10) {
                            return loaded;
                        }
                    } catch (Exception ignored) {
                        // try next quality / candidate
                    }
                }
                return null;
            }

            @Override
            protected void done() {
                if (gen != loadGeneration.get()) {
                    return;
                }
                try {
                    Image loaded = get();
                    if (loaded != null) {
                        image = loaded;
                        repaint();
                    }
                } catch (Exception ignored) {
                    // keep fallback art
                }
            }
        };
        worker.execute();
    }

    private static String[] buildCandidateUrls(String thumbnailUrl, String videoId) {
        java.util.LinkedHashSet<String> urls = new java.util.LinkedHashSet<>();
        if (thumbnailUrl != null && !thumbnailUrl.isBlank()) {
            urls.add(thumbnailUrl.trim());
        }
        if (videoId != null && !videoId.isBlank()) {
            String id = videoId.trim();
            urls.add("https://img.youtube.com/vi/" + id + "/maxresdefault.jpg");
            urls.add("https://img.youtube.com/vi/" + id + "/sddefault.jpg");
            urls.add("https://img.youtube.com/vi/" + id + "/hqdefault.jpg");
            urls.add("https://img.youtube.com/vi/" + id + "/mqdefault.jpg");
            urls.add("https://i.ytimg.com/vi/" + id + "/hqdefault.jpg");
        }
        return urls.toArray(String[]::new);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D round = new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 16, 16);
            g2.setClip(round);

            if (image != null) {
                drawCoverImage(g2, w, h);
            } else {
                drawFallback(g2, w, h);
            }

            // Bottom gradient for readability
            g2.setPaint(new java.awt.GradientPaint(
                    0, h * 0.55f, new Color(0, 0, 0, 0),
                    0, h, new Color(0, 0, 0, 160)
            ));
            g2.fillRect(0, (int) (h * 0.55), w, h);

            // Play badge
            int cx = w / 2;
            int cy = h / 2;
            g2.setColor(new Color(0, 0, 0, 120));
            g2.fillOval(cx - 34, cy - 34, 68, 68);
            g2.setColor(Color.WHITE);
            g2.fillPolygon(new int[]{cx - 10, cx - 10, cx + 18}, new int[]{cy - 16, cy + 16, cy}, 3);

            g2.setFont(getFont().deriveFont(Font.BOLD, 12f));
            String badge = kind.toUpperCase();
            int bw = g2.getFontMetrics().stringWidth(badge) + 16;
            g2.setColor(AppColors.ACCENT);
            g2.fillRoundRect(14, 14, bw, 24, 8, 8);
            g2.setColor(Color.WHITE);
            g2.drawString(badge, 22, 31);

            g2.setFont(getFont().deriveFont(Font.BOLD, 16f));
            g2.setColor(Color.WHITE);
            String clipped = clip(g2, title, w - 28);
            g2.drawString(clipped, 14, h - 18);

            g2.setClip(null);
            g2.setStroke(new BasicStroke(1.2f));
            g2.setColor(AppColors.CARD_BORDER);
            g2.draw(round);
        } finally {
            g2.dispose();
        }
    }

    private void drawCoverImage(Graphics2D g2, int w, int h) {
        int iw = image.getWidth(this);
        int ih = image.getHeight(this);
        if (iw <= 0 || ih <= 0) {
            drawFallback(g2, w, h);
            return;
        }
        double scale = Math.max(w / (double) iw, h / (double) ih);
        int dw = (int) Math.round(iw * scale);
        int dh = (int) Math.round(ih * scale);
        int x = (w - dw) / 2;
        int y = (h - dh) / 2;
        g2.drawImage(image, x, y, dw, dh, this);
    }

    private void drawFallback(Graphics2D g2, int w, int h) {
        g2.setPaint(new java.awt.GradientPaint(
                0, 0, new Color(30, 64, 175),
                w, h, new Color(15, 23, 42)
        ));
        g2.fillRect(0, 0, w, h);
        g2.setColor(new Color(255, 255, 255, 28));
        g2.fillOval(w - 180, -40, 240, 240);
        g2.fillOval(-60, h - 140, 200, 200);
    }

    private static String clip(Graphics2D g2, String text, int maxWidth) {
        if (g2.getFontMetrics().stringWidth(text) <= maxWidth) {
            return text;
        }
        String dots = "…";
        int end = text.length();
        while (end > 0 && g2.getFontMetrics().stringWidth(text.substring(0, end) + dots) > maxWidth) {
            end--;
        }
        return end <= 0 ? dots : text.substring(0, end) + dots;
    }
}
