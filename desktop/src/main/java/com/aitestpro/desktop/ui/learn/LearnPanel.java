package com.aitestpro.desktop.ui.learn;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Image;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Coursera-style Learn hub: curriculum left, lecture center, like/comments right.
 */
public class LearnPanel extends JPanel {

    private final BackendApiClient apiClient;
    private final JPanel curriculumList = new JPanel();
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel lectureTitle = new JLabel("Select a lecture");
    private final JLabel lectureMeta = new JLabel(" ");
    private final JLabel lectureDesc = new JLabel(" ");
    private final LectureThumbnailPanel thumbnailPanel = new LectureThumbnailPanel();
    private final JButton watchButton = accentButton("▶ Watch on YouTube");
    private final JButton completeButton = accentButton("✓ Mark complete & continue");
    private final JButton continueButton = accentButton("Continue lectures →");
    private final JButton prevButton = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("← Previous");
    private final JButton nextButton = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Next →");
    private final JButton likeButton = accentButton("♡ Like");
    private final JLabel likeCountLabel = new JLabel("0 likes");
    private final JLabel progressLabel = new JLabel("Progress: 0%");
    private final JProgressBar progressBar = new JProgressBar(0, 100);
    private final JPanel commentsList = new JPanel();
    private final JTextArea commentInput = new JTextArea(3, 24);
    private final JButton postCommentButton = accentButton("Post comment");

    private final List<JsonNode> lessons = new ArrayList<>();
    private final Map<String, JButton> lessonButtons = new LinkedHashMap<>();
    private final Set<String> completedKeys = new HashSet<>();
    private final Set<String> startedKeys = new HashSet<>();
    private String continueLessonKey;
    private String activeLessonKey;
    private int activeIndex = -1;
    private int totalAvailable;
    private boolean hasMoreVideos = true;
    private boolean loadingMore;
    private final JLabel videoCountLabel = new JLabel("Videos: 0 / 0");
    private final JButton addMoreButton = accentButton("+ Add More Videos");
    private JScrollPane curriculumScroll;

    public LearnPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout(12, 12));
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        add(statusLabel, BorderLayout.SOUTH);

        thumbnailPanel.setOnClick(this::openActiveVideo);
        watchButton.addActionListener(e -> openActiveVideo());
        completeButton.addActionListener(e -> markCompleteAndContinue());
        continueButton.addActionListener(e -> jumpToContinueLesson());
        prevButton.addActionListener(e -> moveLesson(-1));
        nextButton.addActionListener(e -> moveLesson(1));
        likeButton.addActionListener(e -> toggleLike());
        postCommentButton.addActionListener(e -> postComment());
    }

    public void onActivated() {
        reloadCatalog();
    }

    private JPanel buildHeader() {
        JPanel header = com.aitestpro.desktop.ui.components.UiKit.pageHeader(
                "Learn Software Testing",
                "Continue lectures anytime — your progress is saved. New tester → expert + AI TestPro guides.");

        progressBar.setValue(0);
        progressBar.setStringPainted(true);
        progressBar.setPreferredSize(new Dimension(220, 18));
        progressBar.setForeground(AppColors.ACCENT);
        progressLabel.setForeground(AppColors.TEXT_SECONDARY);
        JPanel progressBlock = new JPanel();
        progressBlock.setOpaque(false);
        progressBlock.setLayout(new BoxLayout(progressBlock, BoxLayout.Y_AXIS));
        progressBlock.add(progressLabel);
        progressBlock.add(Box.createVerticalStrut(4));
        videoCountLabel.setForeground(AppColors.TEXT_SECONDARY);
        progressBlock.add(progressBar);
        progressBlock.add(Box.createVerticalStrut(8));
        progressBlock.add(videoCountLabel);
        progressBlock.add(Box.createVerticalStrut(4));
        progressBlock.add(continueButton);

        header.add(progressBlock, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);

        curriculumList.setLayout(new BoxLayout(curriculumList, BoxLayout.Y_AXIS));
        curriculumList.setBackground(AppColors.CARD_BG);
        curriculumList.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        curriculumScroll = new JScrollPane(curriculumList);
        curriculumScroll.setPreferredSize(new Dimension(280, 100));
        curriculumScroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        curriculumScroll.getVerticalScrollBar().setUnitIncrement(14);
        curriculumScroll.getViewport().setBackground(AppColors.CARD_BG);
        curriculumScroll.getVerticalScrollBar().addAdjustmentListener(e -> {
            if (e.getValueIsAdjusting() || loadingMore || !hasMoreVideos) {
                return;
            }
            var bar = curriculumScroll.getVerticalScrollBar();
            if (bar.getMaximum() - bar.getValue() - bar.getVisibleAmount() <= 24) {
                loadMoreVideos(false);
            }
        });
        addMoreButton.addActionListener(ev -> loadMoreVideos(true));

        JPanel center = buildLecturePane();
        JPanel right = buildEngagementPane();

        body.add(curriculumScroll, BorderLayout.WEST);
        body.add(center, BorderLayout.CENTER);
        body.add(right, BorderLayout.EAST);
        return body;
    }

    private JPanel buildLecturePane() {
        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setBackground(AppColors.CARD_BG);
        center.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));

        lectureTitle.setFont(lectureTitle.getFont().deriveFont(Font.BOLD, 20f));
        lectureTitle.setForeground(AppColors.TEXT_PRIMARY);
        lectureMeta.setForeground(AppColors.ACCENT);
        lectureMeta.setFont(lectureMeta.getFont().deriveFont(Font.BOLD, 12f));
        lectureDesc.setForeground(AppColors.TEXT_SECONDARY);
        lectureDesc.setBorder(new EmptyBorder(8, 0, 8, 0));

        thumbnailPanel.setPreferredSize(new Dimension(640, 360));

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        nav.setOpaque(false);
        nav.add(prevButton);
        nav.add(watchButton);
        nav.add(completeButton);
        nav.add(nextButton);

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.add(lectureMeta);
        north.add(Box.createVerticalStrut(4));
        north.add(lectureTitle);
        north.add(lectureDesc);

        center.add(north, BorderLayout.NORTH);
        center.add(thumbnailPanel, BorderLayout.CENTER);
        center.add(nav, BorderLayout.SOUTH);
        return center;
    }

    private JPanel buildEngagementPane() {
        JPanel right = new JPanel(new BorderLayout(0, 10));
        right.setPreferredSize(new Dimension(320, 100));
        right.setBackground(AppColors.CARD_BG);
        right.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)
        ));

        JLabel sideTitle = new JLabel("Lecture feedback");
        sideTitle.setFont(sideTitle.getFont().deriveFont(Font.BOLD, 15f));
        sideTitle.setForeground(AppColors.TEXT_PRIMARY);
        JLabel sideHint = new JLabel("<html>Like this lesson or request a different topic / upgrade.</html>");
        sideHint.setForeground(AppColors.TEXT_SECONDARY);

        JPanel likeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        likeRow.setOpaque(false);
        likeCountLabel.setForeground(AppColors.TEXT_SECONDARY);
        likeRow.add(likeButton);
        likeRow.add(likeCountLabel);

        commentsList.setLayout(new BoxLayout(commentsList, BoxLayout.Y_AXIS));
        commentsList.setOpaque(false);
        JScrollPane commentsScroll = new JScrollPane(commentsList);
        commentsScroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        commentsScroll.getViewport().setBackground(AppColors.CARD_BG);
        commentsScroll.getVerticalScrollBar().setUnitIncrement(12);

        commentInput.setLineWrap(true);
        commentInput.setWrapStyleWord(true);
        commentInput.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));
        JLabel commentLbl = new JLabel("Suggest an upgrade or ask a question");
        commentLbl.setForeground(AppColors.TEXT_SECONDARY);

        JPanel composer = new JPanel(new BorderLayout(0, 6));
        composer.setOpaque(false);
        composer.add(commentLbl, BorderLayout.NORTH);
        composer.add(new JScrollPane(commentInput), BorderLayout.CENTER);
        composer.add(postCommentButton, BorderLayout.SOUTH);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(sideTitle);
        top.add(Box.createVerticalStrut(4));
        top.add(sideHint);
        top.add(Box.createVerticalStrut(10));
        top.add(likeRow);
        top.add(Box.createVerticalStrut(10));
        JLabel commentsHdr = new JLabel("Comments");
        commentsHdr.setFont(commentsHdr.getFont().deriveFont(Font.BOLD, 13f));
        commentsHdr.setForeground(AppColors.TEXT_PRIMARY);
        top.add(commentsHdr);

        right.add(top, BorderLayout.NORTH);
        right.add(commentsScroll, BorderLayout.CENTER);
        right.add(composer, BorderLayout.SOUTH);
        return right;
    }

    private void reloadCatalog() {
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        statusLabel.setText("Loading lectures…");
        SwingWorker<Object[], Void> worker = new SwingWorker<>() {
            @Override
            protected Object[] doInBackground() throws Exception {
                JsonNode page = apiClient.getLearnCatalogPage(0, 28);
                JsonNode progress = apiClient.getLearnProgress();
                return new Object[]{page, progress};
            }

            @Override
            protected void done() {
                try {
                    Object[] result = get();
                    JsonNode page = (JsonNode) result[0];
                    JsonNode progress = (JsonNode) result[1];
                    lessons.clear();
                    for (JsonNode item : page.path("items")) {
                        lessons.add(item);
                    }
                    totalAvailable = page.path("totalCount").asInt(lessons.size());
                    hasMoreVideos = page.path("hasMore").asBoolean(false);
                    applyProgress(progress);
                    renderCurriculum();
                    updateVideoCount();
                    int resumeIndex = indexOfLessonKey(continueLessonKey);
                    if (resumeIndex < 0) {
                        resumeIndex = 0;
                    }
                    if (!lessons.isEmpty()) {
                        selectLesson(resumeIndex);
                    }
                    statusLabel.setForeground(AppColors.TEXT_SECONDARY);
                    statusLabel.setText(lessons.size() + " shown · " + totalAvailable
                            + " available — Continue lectures to resume");
                } catch (Exception ex) {
                    statusLabel.setForeground(AppColors.DANGER);
                    statusLabel.setText(root(ex));
                }
            }
        };
        worker.execute();
    }

    private void applyProgress(JsonNode progress) {
        completedKeys.clear();
        startedKeys.clear();
        continueLessonKey = progress.path("continueLessonKey").asText(null);
        for (JsonNode n : progress.path("completedLessonKeys")) {
            completedKeys.add(n.asText());
        }
        for (JsonNode n : progress.path("startedLessonKeys")) {
            startedKeys.add(n.asText());
        }
        int percent = progress.path("percentComplete").asInt(0);
        int done = progress.path("completedCount").asInt(0);
        int total = progress.path("totalCount").asInt(lessons.size());
        progressBar.setValue(percent);
        progressBar.setString(percent + "%");
        String continueTitle = progress.path("continueLessonTitle").asText("next lecture");
        progressLabel.setText("Progress: " + done + " / " + total + " complete");
        continueButton.setText(done >= total && total > 0
                ? "✓ Journey complete — review"
                : "Continue lectures → " + continueTitle);
    }

    private int indexOfLessonKey(String key) {
        if (key == null || key.isBlank()) {
            return -1;
        }
        for (int i = 0; i < lessons.size(); i++) {
            if (key.equals(lessons.get(i).path("key").asText())) {
                return i;
            }
        }
        return -1;
    }

    private void jumpToContinueLesson() {
        int idx = indexOfLessonKey(continueLessonKey);
        if (idx >= 0) {
            selectLesson(idx);
        } else if (!lessons.isEmpty()) {
            selectLesson(0);
        }
    }

    private void renderCurriculum() {
        curriculumList.removeAll();
        lessonButtons.clear();
        String lastLevel = null;
        for (int i = 0; i < lessons.size(); i++) {
            JsonNode lesson = lessons.get(i);
            String levelTitle = lesson.path("levelTitle").asText();
            if (!levelTitle.equals(lastLevel)) {
                JLabel section = new JLabel(levelTitle);
                section.setFont(section.getFont().deriveFont(Font.BOLD, 12f));
                section.setForeground(AppColors.TEXT_SECONDARY);
                section.setBorder(BorderFactory.createEmptyBorder(12, 6, 6, 6));
                section.setAlignmentX(LEFT_ALIGNMENT);
                curriculumList.add(section);
                lastLevel = levelTitle;
            }
            int index = i;
            String key = lesson.path("key").asText();
            String mark = completedKeys.contains(key) ? "✓ " : (startedKeys.contains(key) ? "● " : "");
            String title = mark + lesson.path("order").asInt() + ". " + lesson.path("title").asText();
            JButton btn = new JButton("<html><body style='width:150px;text-align:left'>" + title + "</body></html>");
            btn.setHorizontalAlignment(SwingConstants.LEFT);
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.setAlignmentX(LEFT_ALIGNMENT);
            btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
            btn.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            btn.setIconTextGap(10);
            btn.addActionListener(e -> selectLesson(index));
            lessonButtons.put(key, btn);
            curriculumList.add(btn);
            loadCurriculumThumb(btn, lesson);
        }
        curriculumList.add(Box.createVerticalStrut(10));
        addMoreButton.setAlignmentX(LEFT_ALIGNMENT);
        addMoreButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        addMoreButton.setEnabled(hasMoreVideos && !loadingMore);
        addMoreButton.setText(hasMoreVideos ? "+ Add More Videos" : "No more videos");
        curriculumList.add(addMoreButton);
        curriculumList.add(Box.createVerticalStrut(12));
        curriculumList.revalidate();
        curriculumList.repaint();
    }

    private void updateVideoCount() {
        videoCountLabel.setText("Videos: " + lessons.size() + " / " + totalAvailable);
    }

    private void loadMoreVideos(boolean fromButton) {
        if (loadingMore || !hasMoreVideos) {
            if (fromButton && !hasMoreVideos) {
                statusLabel.setForeground(AppColors.TEXT_SECONDARY);
                statusLabel.setText("No additional videos available right now.");
            }
            return;
        }
        loadingMore = true;
        addMoreButton.setEnabled(false);
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        statusLabel.setText(fromButton ? "Loading 10 more videos…" : "Loading more…");
        final int offset = lessons.size();
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.loadMoreLearnVideos(offset, 10);
            }

            @Override
            protected void done() {
                loadingMore = false;
                try {
                    JsonNode page = get();
                    int before = lessons.size();
                    Set<String> existing = new HashSet<>();
                    for (JsonNode lesson : lessons) {
                        existing.add(lesson.path("key").asText());
                    }
                    int added = 0;
                    for (JsonNode item : page.path("items")) {
                        String key = item.path("key").asText();
                        if (key.isBlank() || existing.contains(key)) {
                            continue;
                        }
                        lessons.add(item);
                        existing.add(key);
                        added++;
                    }
                    totalAvailable = page.path("totalCount").asInt(totalAvailable);
                    hasMoreVideos = page.path("hasMore").asBoolean(false);
                    String message = page.path("message").asText("");
                    renderCurriculum();
                    updateVideoCount();
                    refreshCurriculumMarks();
                    if (added == 0) {
                        hasMoreVideos = false;
                        addMoreButton.setEnabled(false);
                        addMoreButton.setText("No more videos");
                        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
                        statusLabel.setText(message.isBlank()
                                ? "No additional videos available right now."
                                : message);
                    } else {
                        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
                        statusLabel.setText("Added " + added + " videos · showing " + lessons.size()
                                + " of " + totalAvailable);
                        if (fromButton && before < lessons.size()) {
                            selectLesson(before);
                        }
                    }
                } catch (Exception ex) {
                    addMoreButton.setEnabled(hasMoreVideos);
                    statusLabel.setForeground(AppColors.DANGER);
                    statusLabel.setText(root(ex));
                }
            }
        };
        worker.execute();
    }

    private void selectLesson(int index) {
        if (index < 0 || index >= lessons.size()) {
            return;
        }
        activeIndex = index;
        JsonNode lesson = lessons.get(index);
        activeLessonKey = lesson.path("key").asText();
        highlightCurriculum();

        String duration = lesson.path("durationLabel").asText("");
        lectureMeta.setText(lesson.path("levelTitle").asText()
                + "  ·  Lecture " + lesson.path("order").asInt()
                + "  ·  " + lesson.path("difficulty").asText(lesson.path("kind").asText())
                + "  ·  " + lesson.path("category").asText("General")
                + (duration.isBlank() ? "" : "  ·  " + duration));
        lectureTitle.setText(lesson.path("title").asText());
        lectureDesc.setText("<html><body style='width:520px'>" + lesson.path("description").asText() + "</body></html>");
        watchButton.setText("PLAYLIST".equals(lesson.path("kind").asText())
                ? "▶ Open playlist on YouTube"
                : "▶ Watch / Play video");
        thumbnailPanel.showLesson(
                lesson.path("title").asText(),
                lesson.path("kind").asText("VIDEO"),
                lesson.path("thumbnailUrl").asText(null),
                lesson.path("thumbnailVideoId").asText(null)
        );
        prevButton.setEnabled(index > 0);
        nextButton.setEnabled(index < lessons.size() - 1);
        boolean done = completedKeys.contains(activeLessonKey);
        completeButton.setText(done ? "✓ Completed — go to next" : "✓ Mark complete & continue");
        completeButton.setEnabled(true);
        loadEngagement();
        markLessonStarted(activeLessonKey);
    }

    private void markLessonStarted(String key) {
        if (key == null || key.isBlank()) {
            return;
        }
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.updateLearnProgress(key, "STARTED");
            }

            @Override
            protected void done() {
                try {
                    applyProgress(get());
                    refreshCurriculumMarks();
                } catch (Exception ignored) {
                    // non-fatal
                }
            }
        };
        worker.execute();
    }

    private void markCompleteAndContinue() {
        if (activeLessonKey == null) {
            return;
        }
        String key = activeLessonKey;
        int nextIndex = activeIndex + 1;
        completeButton.setEnabled(false);
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.updateLearnProgress(key, "COMPLETED");
            }

            @Override
            protected void done() {
                completeButton.setEnabled(true);
                try {
                    applyProgress(get());
                    refreshCurriculumMarks();
                    if (nextIndex < lessons.size()) {
                        selectLesson(nextIndex);
                        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
                        statusLabel.setText("Lecture completed — continuing to the next one");
                    } else {
                        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
                        statusLabel.setText("All lectures complete — great work!");
                        completeButton.setText("✓ Journey complete");
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(LearnPanel.this, root(ex), "Progress failed",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void refreshCurriculumMarks() {
        for (int i = 0; i < lessons.size(); i++) {
            JsonNode lesson = lessons.get(i);
            String key = lesson.path("key").asText();
            JButton btn = lessonButtons.get(key);
            if (btn == null) {
                continue;
            }
            String mark = completedKeys.contains(key) ? "✓ " : (startedKeys.contains(key) ? "● " : "");
            String title = mark + lesson.path("order").asInt() + ". " + lesson.path("title").asText();
            btn.setText("<html><body style='width:150px;text-align:left'>" + title + "</body></html>");
        }
        highlightCurriculum();
    }

    private void loadCurriculumThumb(JButton btn, JsonNode lesson) {
        String videoId = lesson.path("thumbnailVideoId").asText(null);
        String thumbUrl = lesson.path("thumbnailUrl").asText(null);
        if ((videoId == null || videoId.isBlank()) && (thumbUrl == null || thumbUrl.isBlank())) {
            return;
        }
        SwingWorker<ImageIcon, Void> worker = new SwingWorker<>() {
            @Override
            protected ImageIcon doInBackground() {
                String[] urls = {
                        thumbUrl,
                        videoId == null ? null : "https://img.youtube.com/vi/" + videoId + "/mqdefault.jpg",
                        videoId == null ? null : "https://img.youtube.com/vi/" + videoId + "/hqdefault.jpg",
                        videoId == null ? null : "https://i.ytimg.com/vi/" + videoId + "/mqdefault.jpg"
                };
                for (String url : urls) {
                    if (url == null || url.isBlank()) {
                        continue;
                    }
                    try {
                        Image image = ImageIO.read(new URL(url));
                        if (image != null) {
                            return new ImageIcon(image.getScaledInstance(72, 40, Image.SCALE_SMOOTH));
                        }
                    } catch (Exception ignored) {
                        // try next
                    }
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    ImageIcon icon = get();
                    if (icon != null) {
                        btn.setIcon(icon);
                    }
                } catch (Exception ignored) {
                    // keep text-only button
                }
            }
        };
        worker.execute();
    }

    private void highlightCurriculum() {
        for (Map.Entry<String, JButton> e : lessonButtons.entrySet()) {
            boolean on = e.getKey().equals(activeLessonKey);
            e.getValue().setBackground(on ? AppColors.ACCENT : AppColors.CARD_BG);
            e.getValue().setForeground(on ? Color.WHITE : AppColors.TEXT_PRIMARY);
            e.getValue().setOpaque(true);
            e.getValue().setBorderPainted(false);
        }
    }

    private void moveLesson(int delta) {
        selectLesson(activeIndex + delta);
    }

    private void openActiveVideo() {
        if (activeIndex < 0 || activeIndex >= lessons.size()) {
            return;
        }
        String url = lessons.get(activeIndex).path("url").asText();
        String key = activeLessonKey;
        try {
            Desktop.getDesktop().browse(URI.create(url));
            if (key != null) {
                markLessonStarted(key);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not open browser:\n" + root(ex),
                    "Watch video", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadEngagement() {
        if (activeLessonKey == null) {
            return;
        }
        String key = activeLessonKey;
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.getLearnEngagement(key);
            }

            @Override
            protected void done() {
                try {
                    if (!key.equals(activeLessonKey)) {
                        return;
                    }
                    renderEngagement(get());
                } catch (Exception ex) {
                    statusLabel.setForeground(AppColors.DANGER);
                    statusLabel.setText(root(ex));
                }
            }
        };
        worker.execute();
    }

    private void toggleLike() {
        if (activeLessonKey == null) {
            return;
        }
        String key = activeLessonKey;
        likeButton.setEnabled(false);
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.toggleLearnLike(key);
            }

            @Override
            protected void done() {
                likeButton.setEnabled(true);
                try {
                    if (key.equals(activeLessonKey)) {
                        renderEngagement(get());
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(LearnPanel.this, root(ex), "Like failed",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void postComment() {
        if (activeLessonKey == null) {
            return;
        }
        String body = commentInput.getText() == null ? "" : commentInput.getText().trim();
        if (body.isBlank()) {
            JOptionPane.showMessageDialog(this, "Write a comment or upgrade request first.",
                    "Comment", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String key = activeLessonKey;
        postCommentButton.setEnabled(false);
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                ObjectNode json = apiClient.mapper().createObjectNode();
                json.put("body", body);
                return apiClient.addLearnComment(key, json.toString());
            }

            @Override
            protected void done() {
                postCommentButton.setEnabled(true);
                try {
                    commentInput.setText("");
                    if (key.equals(activeLessonKey)) {
                        renderEngagement(get());
                    }
                    statusLabel.setForeground(AppColors.TEXT_SECONDARY);
                    statusLabel.setText("Comment saved");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(LearnPanel.this, root(ex), "Comment failed",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void renderEngagement(JsonNode data) {
        boolean liked = data.path("likedByMe").asBoolean(false);
        long likes = data.path("likeCount").asLong(0);
        likeButton.setText(liked ? "♥ Liked" : "♡ Like");
        likeCountLabel.setText(likes + (likes == 1 ? " like" : " likes"));

        commentsList.removeAll();
        JsonNode comments = data.path("comments");
        if (!comments.isArray() || comments.isEmpty()) {
            JLabel empty = new JLabel("<html>No comments yet. Ask for a different video or an upgrade.</html>");
            empty.setForeground(AppColors.TEXT_SECONDARY);
            empty.setAlignmentX(LEFT_ALIGNMENT);
            commentsList.add(empty);
        } else {
            for (JsonNode c : comments) {
                commentsList.add(commentCard(c));
                commentsList.add(Box.createVerticalStrut(8));
            }
        }
        commentsList.revalidate();
        commentsList.repaint();
    }

    private JPanel commentCard(JsonNode c) {
        JPanel card = new JPanel(new BorderLayout(4, 2));
        card.setBackground(AppColors.CONTENT_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        JLabel author = new JLabel(c.path("authorName").asText("User"));
        author.setFont(author.getFont().deriveFont(Font.BOLD, 12f));
        author.setForeground(AppColors.TEXT_PRIMARY);
        JLabel body = new JLabel("<html><body style='width:220px'>" + escape(c.path("body").asText()) + "</body></html>");
        body.setForeground(AppColors.TEXT_SECONDARY);

        card.add(author, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);

        if (c.path("mine").asBoolean(false)) {
            JButton delete = new JButton("Delete");
            delete.setFont(delete.getFont().deriveFont(11f));
            long id = c.path("id").asLong();
            delete.addActionListener(e -> deleteComment(id));
            card.add(delete, BorderLayout.EAST);
        }
        return card;
    }

    private void deleteComment(long commentId) {
        if (activeLessonKey == null) {
            return;
        }
        String key = activeLessonKey;
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.deleteLearnComment(key, commentId);
            }

            @Override
            protected void done() {
                try {
                    if (key.equals(activeLessonKey)) {
                        renderEngagement(get());
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(LearnPanel.this, root(ex), "Delete failed",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private static JButton accentButton(String text) {
        return com.aitestpro.desktop.ui.components.UiKit.primaryButton(text);
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String root(Exception ex) {
        Throwable t = ex;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        if (t instanceof ApiException api) {
            return api.getMessage();
        }
        return ex.getMessage() == null ? String.valueOf(ex) : ex.getMessage();
    }
}
