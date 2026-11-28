package com.aitestpro.desktop.ui.bugs;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/** Threaded bug comments. */
public class BugThreadedCommentsPanel extends JPanel {

    private static final DateTimeFormatter WHEN_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private static final int COLLAPSE_AFTER = 2;

    private final BackendApiClient apiClient;
    private final JPanel threadHost = new JPanel();
    private final JScrollPane threadScroll;
    private final JLabel notificationsBanner = new JLabel(" ");
    private final JPanel replyBanner = new JPanel(new BorderLayout(8, 0));
    private final JLabel replyTargetLabel = new JLabel(" ");
    private final JButton cancelReplyBtn = new JButton("Cancel Reply");
    private final JTextArea composeArea = new JTextArea(3, 40);
    private final JLabel composeTitle = new JLabel("Write a comment");
    private final JButton postBtn;

    private Long bugId;
    private boolean canCompose = true;
    private Long replyToCommentId;
    private String replyToAuthor;
    private String replyToSnippet;
    private Consumer<JsonNode> onBugUpdated = b -> { };
    private Consumer<String> onStatus = s -> { };
    private final Set<Long> collapsedRoots = new HashSet<>();
    private final Set<Long> expandedRoots = new HashSet<>();

    public BugThreadedCommentsPanel(BackendApiClient apiClient, String postButtonLabel) {
        this.apiClient = apiClient;
        this.postBtn = accent(postButtonLabel == null ? "Post Comment" : postButtonLabel);
        setLayout(new BorderLayout(0, 8));
        setOpaque(false);

        threadHost.setLayout(new BoxLayout(threadHost, BoxLayout.Y_AXIS));
        threadHost.setOpaque(false);
        threadScroll = new JScrollPane(threadHost);
        threadScroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        threadScroll.getVerticalScrollBar().setUnitIncrement(22);
        threadScroll.setWheelScrollingEnabled(true);
        threadScroll.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        threadScroll.setPreferredSize(new Dimension(100, 220));

        notificationsBanner.setForeground(AppColors.WARNING);
        notificationsBanner.setFont(notificationsBanner.getFont().deriveFont(Font.PLAIN, 12f));
        notificationsBanner.setBorder(BorderFactory.createEmptyBorder(0, 2, 4, 2));

        replyBanner.setOpaque(true);
        replyBanner.setBackground(blend(AppColors.CARD_BG, AppColors.ACCENT, 0.08f));
        replyBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.ACCENT),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        replyTargetLabel.setForeground(AppColors.TEXT_PRIMARY);
        cancelReplyBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        cancelReplyBtn.addActionListener(e -> clearReplyTarget());
        replyBanner.add(replyTargetLabel, BorderLayout.CENTER);
        replyBanner.add(cancelReplyBtn, BorderLayout.EAST);
        replyBanner.setVisible(false);

        composeArea.setLineWrap(true);
        composeArea.setWrapStyleWord(true);
        composeArea.setToolTipText("Write a comment or reply");
        composeArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                syncPostEnabled();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                syncPostEnabled();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                syncPostEnabled();
            }
        });
        postBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        postBtn.addActionListener(e -> post());

        JPanel composeWrap = new JPanel(new BorderLayout(6, 4));
        composeWrap.setOpaque(false);
        composeTitle.setForeground(AppColors.TEXT_SECONDARY);
        composeTitle.setFont(composeTitle.getFont().deriveFont(Font.BOLD, 12f));
        composeWrap.add(composeTitle, BorderLayout.NORTH);
        composeWrap.add(new JScrollPane(composeArea), BorderLayout.CENTER);
        composeWrap.add(postBtn, BorderLayout.EAST);

        JPanel south = new JPanel();
        south.setOpaque(false);
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        south.add(replyBanner);
        south.add(Box.createVerticalStrut(6));
        south.add(composeWrap);

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(notificationsBanner, BorderLayout.CENTER);

        add(north, BorderLayout.NORTH);
        add(threadScroll, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        syncPostEnabled();
    }

    public void setOnBugUpdated(Consumer<JsonNode> onBugUpdated) {
        this.onBugUpdated = onBugUpdated == null ? b -> { } : onBugUpdated;
    }

    public void setOnStatus(Consumer<String> onStatus) {
        this.onStatus = onStatus == null ? s -> { } : onStatus;
    }

    public void bind(Long bugId, boolean canCompose) {
        this.bugId = bugId;
        this.canCompose = canCompose;
        composeArea.setEditable(canCompose && bugId != null);
        clearReplyTarget();
        syncPostEnabled();
    }

    public void clear() {
        bugId = null;
        collapsedRoots.clear();
        threadHost.removeAll();
        threadHost.add(muted("No comments yet."));
        threadHost.revalidate();
        threadHost.repaint();
        composeArea.setText("");
        clearReplyTarget();
        notificationsBanner.setText(" ");
        syncPostEnabled();
    }

    public String getComposeText() {
        return composeArea.getText() == null ? "" : composeArea.getText().trim();
    }

    public void setComposeText(String text) {
        composeArea.setText(text == null ? "" : text);
        syncPostEnabled();
    }

    public void clearCompose() {
        composeArea.setText("");
        syncPostEnabled();
    }

    /** Draft create: allow typing before a bug id exists; Post still routes via parent. */
    public void setDraftComposeHandler(Runnable draftPoster) {
        // Replace post action when drafting.
        for (var l : postBtn.getActionListeners()) {
            postBtn.removeActionListener(l);
        }
        postBtn.addActionListener(e -> {
            if (bugId == null && draftPoster != null) {
                draftPoster.run();
            } else {
                post();
            }
        });
    }

    public void restoreDefaultPostHandler() {
        for (var l : postBtn.getActionListeners()) {
            postBtn.removeActionListener(l);
        }
        postBtn.addActionListener(e -> post());
    }

    /** Refresh threads from a bug JSON payload (comments array may be nested). */
    public void showComments(JsonNode comments) {
        threadHost.removeAll();
        if (comments == null || !comments.isArray() || comments.isEmpty()) {
            threadHost.add(muted("No comments yet. Start the conversation below."));
        } else {
            for (JsonNode root : comments) {
                long rootId = root.path("id").asLong(0L);
                int replyCount = countReplies(root);
                // Long threads start collapsed; user can expand.
                if (replyCount > COLLAPSE_AFTER && !collapsedRoots.contains(rootId)
                        && !expandedRoots.contains(rootId)) {
                    collapsedRoots.add(rootId);
                }
                appendThread(root, 0, rootId);
            }
        }
        threadHost.revalidate();
        threadHost.repaint();
        loadNotifications();
    }

    public void showFromBug(JsonNode bug) {
        if (bug == null) {
            clear();
            return;
        }
        showComments(bug.path("comments"));
    }

    private void appendThread(JsonNode comment, int depth, long rootId) {
        JsonNode replies = comment.path("replies");
        int replyCount = countReplies(comment);
        boolean isRoot = depth == 0;
        boolean collapsed = isRoot && replyCount > COLLAPSE_AFTER && collapsedRoots.contains(rootId);

        threadHost.add(commentCard(comment, depth, rootId, replyCount, collapsed));
        threadHost.add(Box.createVerticalStrut(6));

        if (!collapsed && replies != null && replies.isArray()) {
            for (JsonNode reply : replies) {
                appendThread(reply, depth + 1, rootId);
            }
        }
    }

    private JPanel commentCard(
            JsonNode c,
            int depth,
            long rootId,
            int replyCount,
            boolean collapsed
    ) {
        int indent = Math.min(depth, 8) * 22;
        JPanel outer = new JPanel(new BorderLayout());
        outer.setOpaque(false);
        outer.setBorder(BorderFactory.createEmptyBorder(0, indent, 0, 0));
        outer.setAlignmentX(LEFT_ALIGNMENT);
        outer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 400));

        JPanel card = new JPanel(new BorderLayout(8, 4));
        card.setBackground(depth == 0 ? AppColors.CARD_BG : AppColors.ACCENT_SOFT);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, depth > 0 ? 3 : 0, 0, 0, AppColors.ACCENT),
                        BorderFactory.createLineBorder(AppColors.CARD_BORDER)
                ),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        String authorName = c.path("authorName").asText("Unknown");
        String username = c.path("authorUsername").asText("");
        String role = c.path("authorRole").asText("");
        String when = formatWhen(c.path("createdAt").asText(""));
        boolean edited = c.path("edited").asBoolean(false);

        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        header.add(avatar(authorName, username), BorderLayout.WEST);

        JPanel meta = new JPanel();
        meta.setOpaque(false);
        meta.setLayout(new BoxLayout(meta, BoxLayout.Y_AXIS));
        JLabel nameLine = new JLabel(authorName
                + (username.isBlank() ? "" : "  @" + username)
                + (role.isBlank() ? "" : " · " + role));
        nameLine.setFont(nameLine.getFont().deriveFont(Font.BOLD, 12f));
        nameLine.setForeground(AppColors.TEXT_PRIMARY);
        JLabel timeLine = new JLabel(when + (edited ? " · Edited" : ""));
        timeLine.setFont(timeLine.getFont().deriveFont(Font.PLAIN, 11f));
        timeLine.setForeground(AppColors.TEXT_SECONDARY);
        meta.add(nameLine);
        meta.add(timeLine);
        header.add(meta, BorderLayout.CENTER);
        card.add(header, BorderLayout.NORTH);

        JTextArea body = new JTextArea(c.path("body").asText(""));
        body.setEditable(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setOpaque(false);
        body.setForeground(AppColors.TEXT_PRIMARY);
        body.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        card.add(body, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.setOpaque(false);

        long commentId = c.path("id").asLong();
        String bodyText = c.path("body").asText("");

        if (canCompose && bugId != null) {
            JButton reply = linkButton("Reply");
            reply.addActionListener(e -> beginReply(commentId, authorName, bodyText));
            actions.add(reply);
        }
        if (c.path("editableByCurrentUser").asBoolean(false)) {
            JButton edit = linkButton("Edit");
            edit.addActionListener(e -> editComment(commentId, bodyText));
            actions.add(edit);
        }
        if (c.path("deletableByCurrentUser").asBoolean(false)
                || c.path("editableByCurrentUser").asBoolean(false)) {
            JButton delete = linkButton("Delete");
            delete.setForeground(AppColors.DANGER);
            delete.addActionListener(e -> deleteComment(commentId));
            actions.add(delete);
        }
        if (depth == 0 && replyCount > COLLAPSE_AFTER) {
            JButton toggle = linkButton(collapsed
                    ? "Show replies (" + replyCount + ")"
                    : "Hide replies (" + replyCount + ")");
            toggle.addActionListener(e -> {
                if (collapsed) {
                    collapsedRoots.remove(rootId);
                    expandedRoots.add(rootId);
                } else {
                    collapsedRoots.add(rootId);
                    expandedRoots.remove(rootId);
                }
                reloadBugCommentsOnly();
            });
            actions.add(toggle);
        } else if (depth == 0 && replyCount > 0 && replyCount <= COLLAPSE_AFTER) {
            JLabel count = new JLabel(replyCount + (replyCount == 1 ? " reply" : " replies"));
            count.setForeground(AppColors.TEXT_SECONDARY);
            count.setFont(count.getFont().deriveFont(11f));
            actions.add(count);
        }

        card.add(actions, BorderLayout.SOUTH);
        outer.add(card, BorderLayout.CENTER);
        return outer;
    }

    private void beginReply(long commentId, String author, String body) {
        replyToCommentId = commentId;
        replyToAuthor = author;
        replyToSnippet = truncate(body, 120);
        replyTargetLabel.setText("<html><b>Replying to " + escape(author) + "</b><br/>"
                + escape(replyToSnippet) + "</html>");
        replyBanner.setVisible(true);
        composeTitle.setText("Write a reply");
        postBtn.setText("Post Reply");
        composeArea.requestFocusInWindow();
        revalidate();
        syncPostEnabled();
    }

    private void clearReplyTarget() {
        replyToCommentId = null;
        replyToAuthor = null;
        replyToSnippet = null;
        replyBanner.setVisible(false);
        composeTitle.setText("Write a comment");
        postBtn.setText("Post Comment");
        revalidate();
        syncPostEnabled();
    }

    private void post() {
        if (bugId == null || !canCompose) {
            return;
        }
        String text = composeArea.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        ObjectNode body = apiClient.mapper().createObjectNode();
        body.put("body", text);
        if (replyToCommentId != null) {
            body.put("parentCommentId", replyToCommentId);
        }
        postBtn.setEnabled(false);
        final Long parentId = replyToCommentId;
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.addBugComment(bugId, body);
            }

            @Override
            protected void done() {
                try {
                    JsonNode updated = get();
                    composeArea.setText("");
                    clearReplyTarget();
                    onBugUpdated.accept(updated);
                    showFromBug(updated);
                    onStatus.accept(parentId == null ? "Comment posted." : "Reply posted.");
                    scrollToBottom();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(BugThreadedCommentsPanel.this, ex.getMessage(),
                            "Comments", JOptionPane.ERROR_MESSAGE);
                    syncPostEnabled();
                }
            }
        };
        worker.execute();
    }

    private void editComment(long commentId, String currentBody) {
        if (bugId == null) {
            return;
        }
        JTextArea area = new JTextArea(4, 40);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setText(currentBody == null ? "" : currentBody);
        int ok = JOptionPane.showConfirmDialog(this, new JScrollPane(area),
                "Edit comment", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        String text = area.getText().trim();
        if (text.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Comment cannot be blank.", "Edit comment",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        ObjectNode body = apiClient.mapper().createObjectNode();
        body.put("body", text);
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.updateBugComment(bugId, commentId, body);
            }

            @Override
            protected void done() {
                try {
                    JsonNode updated = get();
                    onBugUpdated.accept(updated);
                    showFromBug(updated);
                    onStatus.accept("Comment updated.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(BugThreadedCommentsPanel.this, ex.getMessage(),
                            "Edit comment", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void deleteComment(long commentId) {
        if (bugId == null) {
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this,
                "Delete this comment and its replies? This cannot be undone.",
                "Delete comment", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.deleteBugComment(bugId, commentId);
            }

            @Override
            protected void done() {
                try {
                    JsonNode updated = get();
                    onBugUpdated.accept(updated);
                    showFromBug(updated);
                    onStatus.accept("Comment deleted.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(BugThreadedCommentsPanel.this, ex.getMessage(),
                            "Delete comment", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void reloadBugCommentsOnly() {
        if (bugId == null) {
            return;
        }
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.getBug(bugId);
            }

            @Override
            protected void done() {
                try {
                    JsonNode updated = get();
                    onBugUpdated.accept(updated);
                    showFromBug(updated);
                } catch (Exception ignored) {
                    // Keep current view
                }
            }
        };
        worker.execute();
    }

    private void loadNotifications() {
        if (bugId == null) {
            notificationsBanner.setText(" ");
            return;
        }
        final long id = bugId;
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.listBugCommentNotifications(id);
            }

            @Override
            protected void done() {
                try {
                    JsonNode list = get();
                    if (list == null || !list.isArray() || list.isEmpty()) {
                        notificationsBanner.setText(" ");
                        return;
                    }
                    int unread = 0;
                    StringBuilder sb = new StringBuilder("<html>");
                    for (JsonNode n : list) {
                        if (n.path("unread").asBoolean(false)) {
                            unread++;
                            sb.append("• ").append(escape(n.path("message").asText(""))).append("<br/>");
                            long nid = n.path("id").asLong(0L);
                            if (nid > 0) {
                                markReadQuiet(nid);
                            }
                        }
                    }
                    sb.append("</html>");
                    if (unread == 0) {
                        notificationsBanner.setText(" ");
                    } else {
                        notificationsBanner.setText(sb.toString());
                    }
                } catch (Exception ex) {
                    notificationsBanner.setText(" ");
                }
            }
        };
        worker.execute();
    }

    private void markReadQuiet(long notificationId) {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                try {
                    apiClient.markBugCommentNotificationRead(notificationId);
                } catch (Exception ignored) {
                    // best-effort
                }
                return null;
            }
        };
        worker.execute();
    }

    private void syncPostEnabled() {
        boolean ok = canCompose && bugId != null && !composeArea.getText().trim().isEmpty();
        postBtn.setEnabled(ok);
    }

    private void scrollToBottom() {
        javax.swing.SwingUtilities.invokeLater(() -> {
            javax.swing.JScrollBar bar = threadScroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    private static int countReplies(JsonNode node) {
        JsonNode replies = node.path("replies");
        if (replies == null || !replies.isArray()) {
            return 0;
        }
        int total = replies.size();
        for (JsonNode child : replies) {
            total += countReplies(child);
        }
        return total;
    }

    private static JLabel avatar(String name, String username) {
        String source = (name == null || name.isBlank()) ? username : name;
        String initials = initials(source);
        JLabel avatar = new JLabel(initials, javax.swing.SwingConstants.CENTER);
        avatar.setOpaque(true);
        avatar.setBackground(blend(AppColors.ACCENT, Color.WHITE, 0.35f));
        avatar.setForeground(Color.WHITE);
        avatar.setFont(avatar.getFont().deriveFont(Font.BOLD, 11f));
        avatar.setPreferredSize(new Dimension(32, 32));
        avatar.setMinimumSize(new Dimension(32, 32));
        avatar.setMaximumSize(new Dimension(32, 32));
        avatar.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        return avatar;
    }

    private static String initials(String source) {
        if (source == null || source.isBlank()) {
            return "?";
        }
        String[] parts = source.trim().split("\\s+");
        if (parts.length == 1) {
            String p = parts[0];
            return p.length() == 1 ? p.toUpperCase() : p.substring(0, 2).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    private static String formatWhen(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        try {
            return WHEN_FMT.format(Instant.parse(raw));
        } catch (Exception ignored) {
            return raw.length() > 19 ? raw.substring(0, 19).replace('T', ' ') : raw;
        }
    }

    private static JButton linkButton(String text) {
        JButton b = new JButton(text);
        b.setFont(b.getFont().deriveFont(11f));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFocusPainted(false);
        return b;
    }

    private static JButton accent(String text) {
        JButton b = new JButton(text);
        b.setBackground(AppColors.ACCENT);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        return b;
    }

    private static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(AppColors.TEXT_SECONDARY);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private static String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        String t = text.trim().replace('\n', ' ');
        return t.length() <= max ? t : t.substring(0, max) + "…";
    }

    private static String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static Color blend(Color base, Color tint, float amount) {
        float a = Math.max(0f, Math.min(1f, amount));
        int r = Math.round(base.getRed() + (tint.getRed() - base.getRed()) * a);
        int g = Math.round(base.getGreen() + (tint.getGreen() - base.getGreen()) * a);
        int b = Math.round(base.getBlue() + (tint.getBlue() - base.getBlue()) * a);
        return new Color(r, g, b);
    }
}
