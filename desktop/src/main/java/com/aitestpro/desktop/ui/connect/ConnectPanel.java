package com.aitestpro.desktop.ui.connect;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.ui.components.NestedScrollFix;
import com.aitestpro.desktop.ui.components.UiKit;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * Connect hub: login gate, app launcher (Gmail / Meet / Teams / 365 / Excel / Outlook / …),
 * and MySQL-backed team group chat.
 */
public class ConnectPanel extends JPanel {

    private static final String CARD_LOGIN = "login";
    private static final String CARD_HUB = "hub";
    private static final Preferences PREFS = Preferences.userRoot().node("ai-testpro/connect");

    private final BackendApiClient apiClient;
    private final CardLayout cards = new CardLayout();
    private final JPanel cardHost = new JPanel(cards);

    private final JTextField loginEmail = new JTextField(28);
    private final JPasswordField loginPassword = new JPasswordField(28);
    private final JLabel loginStatus = new JLabel(" ");

    private final JPanel appsGrid = new JPanel(new GridLayout(0, 4, 14, 14));
    private final JPanel messagesList = new JPanel();
    private final JComboBox<GroupItem> groupCombo = new JComboBox<>();
    private final JTextArea chatInput = new JTextArea(3, 40);
    private final JLabel hubStatus = new JLabel(" ");
    private final JLabel connectedAs = new JLabel(" ");
    private JScrollPane hubScroll;

    private final List<ConnectAppCatalog.AppTile> apps = new ArrayList<>(ConnectAppCatalog.defaults());
    private Long activeGroupId;

    public ConnectPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        cardHost.setOpaque(false);
        cardHost.add(buildLoginCard(), CARD_LOGIN);
        cardHost.add(buildHubCard(), CARD_HUB);
        add(cardHost, BorderLayout.CENTER);

        loadCustomApps();
        renderApps();
    }

    public void onActivated() {
        setBackground(AppColors.CONTENT_BG);
        if (isConnected()) {
            showHub();
        } else {
            cards.show(cardHost, CARD_LOGIN);
            prefillLogin();
        }
    }

    private JPanel buildLoginCard() {
        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);

        page.add(UiKit.pageHeader(
                "Connect",
                "Link your workspace tools and chat with your team in one place"), BorderLayout.NORTH);

        JPanel formCard = new JPanel();
        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        formCard.setBackground(AppColors.CARD_BG);
        formCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 4, 0, 0, AppColors.ACCENT),
                        BorderFactory.createLineBorder(AppColors.CARD_BORDER)
                ),
                BorderFactory.createEmptyBorder(28, 28, 28, 28)
        ));
        formCard.setMaximumSize(new Dimension(460, 560));
        formCard.setAlignmentX(CENTER_ALIGNMENT);

        JLabel formTitle = new JLabel("Sign in to Connect");
        formTitle.setFont(formTitle.getFont().deriveFont(Font.BOLD, 20f));
        formTitle.setForeground(AppColors.TEXT_PRIMARY);
        formTitle.setAlignmentX(LEFT_ALIGNMENT);

        JLabel formHint = new JLabel("<html>Use your AI TestPro account, or continue with Google / Microsoft.</html>");
        formHint.setForeground(AppColors.TEXT_SECONDARY);
        formHint.setAlignmentX(LEFT_ALIGNMENT);
        formHint.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        JLabel emailLbl = label("Email or username");
        styleField(loginEmail);
        JLabel passLbl = label("Password");
        styleField(loginPassword);

        JButton signIn = UiKit.primaryButton("Sign in to Connect");
        signIn.setAlignmentX(LEFT_ALIGNMENT);
        signIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        signIn.addActionListener(e -> connectWithCredentials());

        JButton googleBtn = providerButton("Continue with Google", new Color(66, 133, 244));
        googleBtn.addActionListener(e -> connectWithProvider(
                "Google",
                "https://accounts.google.com/ServiceLogin"
        ));
        JButton microsoftBtn = providerButton("Continue with Microsoft", new Color(0, 120, 212));
        microsoftBtn.addActionListener(e -> connectWithProvider(
                "Microsoft",
                "https://login.microsoftonline.com/"
        ));

        loginStatus.setAlignmentX(LEFT_ALIGNMENT);
        loginStatus.setForeground(AppColors.TEXT_SECONDARY);

        formCard.add(formTitle);
        formCard.add(formHint);
        formCard.add(Box.createVerticalStrut(18));
        formCard.add(emailLbl);
        formCard.add(Box.createVerticalStrut(4));
        formCard.add(loginEmail);
        formCard.add(Box.createVerticalStrut(12));
        formCard.add(passLbl);
        formCard.add(Box.createVerticalStrut(4));
        formCard.add(loginPassword);
        formCard.add(Box.createVerticalStrut(18));
        formCard.add(signIn);
        formCard.add(Box.createVerticalStrut(14));
        formCard.add(dividerLabel("or connect your workspace"));
        formCard.add(Box.createVerticalStrut(12));
        formCard.add(googleBtn);
        formCard.add(Box.createVerticalStrut(8));
        formCard.add(microsoftBtn);
        formCard.add(Box.createVerticalStrut(14));
        formCard.add(loginStatus);

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(formCard);
        page.add(center, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildHubCard() {
        JPanel page = new JPanel(new BorderLayout(0, 0));
        page.setOpaque(false);

        JPanel header = UiKit.pageHeader(
                "Connect",
                "Open workspace apps or chat with your team");
        connectedAs.setForeground(AppColors.ACCENT);
        connectedAs.setFont(connectedAs.getFont().deriveFont(Font.BOLD, 12f));
        connectedAs.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        JPanel headerWest = new JPanel(new BorderLayout());
        headerWest.setOpaque(false);
        headerWest.add(header, BorderLayout.CENTER);
        headerWest.add(connectedAs, BorderLayout.SOUTH);

        JButton disconnect = UiKit.secondaryButton("Disconnect");
        disconnect.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        disconnect.addActionListener(e -> disconnectConnect());

        JPanel headerBar = new JPanel(new BorderLayout(12, 0));
        headerBar.setOpaque(false);
        headerBar.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        headerBar.add(headerWest, BorderLayout.CENTER);
        headerBar.add(disconnect, BorderLayout.EAST);
        page.add(headerBar, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(buildAppsSection());
        body.add(Box.createVerticalStrut(16));
        body.add(buildChatCard());
        hubStatus.setForeground(AppColors.TEXT_SECONDARY);
        hubStatus.setAlignmentX(LEFT_ALIGNMENT);
        hubStatus.setBorder(BorderFactory.createEmptyBorder(10, 2, 0, 0));
        body.add(hubStatus);

        // Outer page scroll; nested chat panes forward the mouse wheel when at their ends.
        hubScroll = UiKit.scroll(body);
        hubScroll.setBorder(BorderFactory.createEmptyBorder());
        hubScroll.setWheelScrollingEnabled(true);
        hubScroll.getViewport().setBackground(AppColors.CONTENT_BG);
        hubScroll.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        NestedScrollFix.install(hubScroll);
        page.add(hubScroll, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildAppsSection() {
        JPanel appsCard = new JPanel(new BorderLayout(0, 12));
        appsCard.setBackground(AppColors.CARD_BG);
        appsCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));
        appsCard.setAlignmentX(LEFT_ALIGNMENT);
        appsCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        JLabel appsTitle = new JLabel("Workspace apps");
        appsTitle.setFont(appsTitle.getFont().deriveFont(Font.BOLD, 15f));
        appsTitle.setForeground(AppColors.TEXT_PRIMARY);
        JLabel appsSub = new JLabel("Click a tile or Open — launches in your browser");
        appsSub.setForeground(AppColors.TEXT_SECONDARY);
        appsSub.setFont(appsSub.getFont().deriveFont(12f));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(appsTitle);
        titles.add(Box.createVerticalStrut(2));
        titles.add(appsSub);

        JButton addMore = UiKit.secondaryButton("+ Add more");
        addMore.addActionListener(e -> addCustomApp());

        JPanel appsTop = new JPanel(new BorderLayout());
        appsTop.setOpaque(false);
        appsTop.add(titles, BorderLayout.WEST);
        appsTop.add(addMore, BorderLayout.EAST);

        appsGrid.setOpaque(false);
        appsCard.add(appsTop, BorderLayout.NORTH);
        appsCard.add(appsGrid, BorderLayout.CENTER);
        return appsCard;
    }

    private JPanel buildChatCard() {
        JPanel chat = new JPanel(new BorderLayout(8, 10));
        chat.setBackground(AppColors.CARD_BG);
        chat.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));
        chat.setPreferredSize(new Dimension(100, 420));
        chat.setMinimumSize(new Dimension(100, 320));
        chat.setAlignmentX(LEFT_ALIGNMENT);
        chat.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        JLabel chatTitle = new JLabel("Team chat");
        chatTitle.setFont(chatTitle.getFont().deriveFont(Font.BOLD, 15f));
        chatTitle.setForeground(AppColors.TEXT_PRIMARY);
        JLabel chatSub = new JLabel("Messages are stored in MySQL for your signed-in account");
        chatSub.setForeground(AppColors.TEXT_SECONDARY);
        chatSub.setFont(chatSub.getFont().deriveFont(12f));

        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        titleBlock.add(chatTitle);
        titleBlock.add(Box.createVerticalStrut(2));
        titleBlock.add(chatSub);

        groupCombo.setPreferredSize(new Dimension(180, 30));
        groupCombo.addActionListener(e -> {
            GroupItem item = (GroupItem) groupCombo.getSelectedItem();
            activeGroupId = item == null ? null : item.id();
            reloadMessages();
        });
        JButton newGroup = UiKit.secondaryButton("New group");
        newGroup.addActionListener(e -> createGroup());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(groupCombo);
        right.add(newGroup);

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);
        top.add(titleBlock, BorderLayout.WEST);
        top.add(right, BorderLayout.EAST);

        messagesList.setLayout(new BoxLayout(messagesList, BoxLayout.Y_AXIS));
        messagesList.setBackground(AppColors.CONTENT_BG);
        messagesList.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JScrollPane msgScroll = new JScrollPane(messagesList);
        msgScroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        msgScroll.getViewport().setBackground(AppColors.CONTENT_BG);
        msgScroll.getVerticalScrollBar().setUnitIncrement(18);

        chatInput.setLineWrap(true);
        chatInput.setWrapStyleWord(true);
        chatInput.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        chatInput.putClientProperty("JTextArea.placeholderText", "Write a message…");
        JButton send = UiKit.primaryButton("Send");
        send.addActionListener(e -> sendMessage());
        JPanel composer = new JPanel(new BorderLayout(10, 0));
        composer.setOpaque(false);
        composer.add(new JScrollPane(chatInput), BorderLayout.CENTER);
        composer.add(send, BorderLayout.EAST);

        chat.add(top, BorderLayout.NORTH);
        chat.add(msgScroll, BorderLayout.CENTER);
        chat.add(composer, BorderLayout.SOUTH);
        return chat;
    }

    private void prefillLogin() {
        if (UserSession.isSignedIn()) {
            loginEmail.setText(UserSession.getUsername());
        }
    }

    private void connectWithCredentials() {
        String email = loginEmail.getText() == null ? "" : loginEmail.getText().trim();
        char[] pass = loginPassword.getPassword();
        if (email.isBlank() || pass.length == 0) {
            loginStatus.setForeground(AppColors.DANGER);
            loginStatus.setText("Enter email/username and password.");
            return;
        }
        if (UserSession.isSignedIn()
                && (email.equalsIgnoreCase(UserSession.getUsername())
                || email.equalsIgnoreCase(safe(UserSession.getFullName())))) {
            unlockConnect("AI TestPro · " + UserSession.getFullName());
            return;
        }
        loginStatus.setForeground(AppColors.TEXT_SECONDARY);
        loginStatus.setText("Use your AI TestPro account, or Continue with Google / Microsoft.");
    }

    private void connectWithProvider(String provider, String loginUrl) {
        openUrl(loginUrl);
        unlockConnect(provider + " workspace");
    }

    private void unlockConnect(String label) {
        PREFS.putBoolean(prefKey("connected"), true);
        PREFS.put(prefKey("provider"), label);
        loginStatus.setForeground(AppColors.SUCCESS);
        loginStatus.setText("Connected.");
        showHub();
    }

    private void disconnectConnect() {
        PREFS.putBoolean(prefKey("connected"), false);
        PREFS.remove(prefKey("provider"));
        cards.show(cardHost, CARD_LOGIN);
        loginStatus.setText("Disconnected from Connect.");
        loginStatus.setForeground(AppColors.TEXT_SECONDARY);
    }

    private void showHub() {
        cards.show(cardHost, CARD_HUB);
        connectedAs.setText("Connected as  ·  " + PREFS.get(prefKey("provider"), "workspace"));
        renderApps();
        reloadGroups();
    }

    private boolean isConnected() {
        return PREFS.getBoolean(prefKey("connected"), false);
    }

    private static String prefKey(String suffix) {
        long userId = UserSession.isSignedIn() ? UserSession.getUserId() : 0L;
        return "u" + userId + "." + suffix;
    }

    private void renderApps() {
        appsGrid.removeAll();
        for (ConnectAppCatalog.AppTile app : apps) {
            appsGrid.add(buildAppTile(app));
        }
        appsGrid.revalidate();
        appsGrid.repaint();
        if (hubScroll != null) {
            NestedScrollFix.refresh(hubScroll);
        }
    }

    private JPanel buildAppTile(ConnectAppCatalog.AppTile app) {
        JPanel tile = new JPanel(new BorderLayout(10, 8));
        tile.setBackground(AppColors.CARD_BG);
        tile.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 3, 0, 0, app.accent()),
                        BorderFactory.createLineBorder(AppColors.CARD_BORDER)
                ),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)
        ));
        tile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tile.setOpaque(true);

        JLabel glyph = new JLabel(app.glyph(), SwingConstants.CENTER);
        glyph.setOpaque(true);
        glyph.setBackground(AppColors.softTint(app.accent()));
        glyph.setForeground(app.accent());
        glyph.setFont(glyph.getFont().deriveFont(Font.BOLD, 14f));
        glyph.setPreferredSize(new Dimension(40, 40));
        glyph.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        JLabel name = new JLabel(app.name());
        name.setFont(name.getFont().deriveFont(Font.BOLD, 13f));
        name.setForeground(AppColors.TEXT_PRIMARY);
        JLabel sub = new JLabel(app.subtitle());
        sub.setForeground(AppColors.TEXT_SECONDARY);
        sub.setFont(sub.getFont().deriveFont(11f));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(name);
        text.add(Box.createVerticalStrut(2));
        text.add(sub);

        JButton open = UiKit.secondaryButton("Open");
        open.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        open.addActionListener(e -> openUrl(app.url()));

        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);
        top.add(glyph, BorderLayout.WEST);
        top.add(text, BorderLayout.CENTER);

        tile.add(top, BorderLayout.CENTER);
        tile.add(open, BorderLayout.SOUTH);
        tile.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (!(e.getSource() instanceof JButton)) {
                    openUrl(app.url());
                }
            }

            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                tile.setBackground(AppColors.ACCENT_SOFT);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                tile.setBackground(AppColors.CARD_BG);
            }
        });
        return tile;
    }

    private void addCustomApp() {
        JTextField name = new JTextField();
        JTextField url = new JTextField("https://");
        Object[] fields = {"App name", name, "URL", url};
        int ok = JOptionPane.showConfirmDialog(this, fields, "Add more apps", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        String n = name.getText() == null ? "" : name.getText().trim();
        String u = url.getText() == null ? "" : url.getText().trim();
        if (n.isBlank() || !(u.startsWith("http://") || u.startsWith("https://"))) {
            JOptionPane.showMessageDialog(this, "Enter a name and a valid http(s) URL.",
                    "Invalid app", JOptionPane.WARNING_MESSAGE);
            return;
        }
        ConnectAppCatalog.AppTile tile = new ConnectAppCatalog.AppTile(
                "custom_" + System.currentTimeMillis(),
                n,
                "Custom app",
                u,
                AppColors.ACCENT,
                n.substring(0, 1).toUpperCase()
        );
        apps.add(tile);
        saveCustomApps();
        renderApps();
    }

    private void loadCustomApps() {
        String raw = PREFS.get(prefKey("customApps"), "");
        if (raw.isBlank()) {
            return;
        }
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode arr = mapper.readTree(raw);
            for (JsonNode n : arr) {
                apps.add(new ConnectAppCatalog.AppTile(
                        n.path("id").asText(),
                        n.path("name").asText(),
                        n.path("subtitle").asText("Custom app"),
                        n.path("url").asText(),
                        new Color(n.path("accent").asInt(AppColors.ACCENT.getRGB())),
                        n.path("glyph").asText("A")
                ));
            }
        } catch (Exception ignored) {
            // ignore corrupt prefs
        }
    }

    private void saveCustomApps() {
        try {
            ObjectMapper mapper = new ObjectMapper();
            var arr = mapper.createArrayNode();
            for (ConnectAppCatalog.AppTile app : apps) {
                if (!app.id().startsWith("custom_")) {
                    continue;
                }
                ObjectNode n = arr.addObject();
                n.put("id", app.id());
                n.put("name", app.name());
                n.put("subtitle", app.subtitle());
                n.put("url", app.url());
                n.put("accent", app.accent().getRGB());
                n.put("glyph", app.glyph());
            }
            PREFS.put(prefKey("customApps"), arr.toString());
        } catch (Exception ignored) {
            // ignore
        }
    }

    private void reloadGroups() {
        hubStatus.setForeground(AppColors.TEXT_SECONDARY);
        hubStatus.setText("Loading groups…");
        SwingWorker<List<JsonNode>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<JsonNode> doInBackground() throws Exception {
                return apiClient.getConnectGroups();
            }

            @Override
            protected void done() {
                try {
                    List<JsonNode> groups = get();
                    groupCombo.removeAllItems();
                    for (JsonNode g : groups) {
                        groupCombo.addItem(new GroupItem(g.path("id").asLong(), g.path("name").asText()));
                    }
                    if (groupCombo.getItemCount() > 0) {
                        groupCombo.setSelectedIndex(0);
                    }
                    hubStatus.setForeground(AppColors.TEXT_SECONDARY);
                    hubStatus.setText(groups.size() + " group(s) · MySQL-backed chat");
                } catch (Exception ex) {
                    hubStatus.setForeground(AppColors.DANGER);
                    hubStatus.setText(root(ex));
                }
            }
        };
        worker.execute();
    }

    private void createGroup() {
        String name = JOptionPane.showInputDialog(this, "Group name", "New team group", JOptionPane.PLAIN_MESSAGE);
        if (name == null || name.isBlank()) {
            return;
        }
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                ObjectMapper mapper = new ObjectMapper();
                ObjectNode body = mapper.createObjectNode();
                body.put("name", name.trim());
                body.put("description", "Team group created from Connect");
                return apiClient.createConnectGroup(body.toString());
            }

            @Override
            protected void done() {
                try {
                    get();
                    reloadGroups();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ConnectPanel.this, root(ex),
                            "Create group failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void reloadMessages() {
        if (activeGroupId == null) {
            messagesList.removeAll();
            messagesList.revalidate();
            messagesList.repaint();
            return;
        }
        final long groupId = activeGroupId;
        SwingWorker<List<JsonNode>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<JsonNode> doInBackground() throws Exception {
                return apiClient.getConnectMessages(groupId);
            }

            @Override
            protected void done() {
                try {
                    List<JsonNode> messages = get();
                    messagesList.removeAll();
                    if (messages.isEmpty()) {
                        JLabel empty = new JLabel("No messages yet — say hello to your team.");
                        empty.setForeground(AppColors.TEXT_SECONDARY);
                        empty.setAlignmentX(LEFT_ALIGNMENT);
                        empty.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 4));
                        messagesList.add(empty);
                    } else {
                        for (JsonNode m : messages) {
                            messagesList.add(buildMessageBubble(m));
                            messagesList.add(Box.createVerticalStrut(8));
                        }
                    }
                    messagesList.revalidate();
                    messagesList.repaint();
                    if (hubScroll != null) {
                        NestedScrollFix.refresh(hubScroll);
                    }
                } catch (Exception ex) {
                    hubStatus.setForeground(AppColors.DANGER);
                    hubStatus.setText(root(ex));
                }
            }
        };
        worker.execute();
    }

    private JPanel buildMessageBubble(JsonNode m) {
        boolean mine = UserSession.isSignedIn()
                && m.path("senderId").asLong(0) == UserSession.getUserId();

        JPanel bubble = new JPanel(new BorderLayout(0, 4));
        bubble.setAlignmentX(LEFT_ALIGNMENT);
        bubble.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        bubble.setBackground(mine ? AppColors.ACCENT_SOFT : AppColors.CARD_BG);
        bubble.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, mine ? 3 : 0, 0, mine ? 0 : 3,
                                mine ? AppColors.ACCENT : AppColors.CARD_BORDER),
                        BorderFactory.createLineBorder(AppColors.CARD_BORDER)
                ),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        String sender = m.path("senderName").asText("Member");
        String when = m.path("createdAt").asText("");
        if (when.length() > 19) {
            when = when.substring(0, 19).replace('T', ' ');
        }
        JLabel meta = new JLabel(sender + (when.isBlank() ? "" : "  ·  " + when));
        meta.setFont(meta.getFont().deriveFont(Font.BOLD, 11.5f));
        meta.setForeground(AppColors.TEXT_SECONDARY);

        JLabel body = new JLabel("<html><body style='width:420px'>"
                + escape(m.path("body").asText("")) + "</body></html>");
        body.setForeground(AppColors.TEXT_PRIMARY);

        bubble.add(meta, BorderLayout.NORTH);
        bubble.add(body, BorderLayout.CENTER);
        return bubble;
    }

    private void sendMessage() {
        if (activeGroupId == null) {
            return;
        }
        String body = chatInput.getText() == null ? "" : chatInput.getText().trim();
        if (body.isBlank()) {
            return;
        }
        final long groupId = activeGroupId;
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                ObjectMapper mapper = new ObjectMapper();
                ObjectNode json = mapper.createObjectNode();
                json.put("body", body);
                return apiClient.postConnectMessage(groupId, json.toString());
            }

            @Override
            protected void done() {
                try {
                    get();
                    chatInput.setText("");
                    reloadMessages();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ConnectPanel.this, root(ex),
                            "Send failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private static void openUrl(String url) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Could not open: " + url,
                    "Open failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void styleField(javax.swing.JComponent field) {
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        field.setAlignmentX(LEFT_ALIGNMENT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
    }

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(AppColors.TEXT_SECONDARY);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 12f));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private static JLabel dividerLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(AppColors.TEXT_SECONDARY);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private static JButton providerButton(String text, Color color) {
        JButton b = UiKit.primaryButton(text);
        b.setBackground(color);
        b.setAlignmentX(LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String escape(String raw) {
        return raw == null ? "" : raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String root(Exception ex) {
        Throwable t = ex;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        if (t instanceof ApiException api) {
            return api.getMessage();
        }
        return t.getMessage() == null ? t.toString() : t.getMessage();
    }

    private record GroupItem(long id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }
}
