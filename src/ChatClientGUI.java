import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;

/**
 * Modern Java Swing GUI real-time chat client using TCP Socket networking.
 * Connects to the exact same ChatServer protocol as ChatClient (CLI).
 *
 * Usage: java ChatClientGUI [host] [port]
 * Defaults: localhost 5000
 */
public class ChatClientGUI extends JFrame {
    // Design palette
    private static final Color NAVY = new Color(0x17, 0x2B, 0x3A);
    private static final Color PRIMARY_BLUE = new Color(0x25, 0x63, 0xEB);
    private static final Color PRIMARY_BLUE_HOVER = new Color(0x1D, 0x4E, 0xD8);
    private static final Color PRIMARY_BLUE_DISABLED = new Color(0x94, 0xA3, 0xB8);
    private static final Color SIDEBAR_BG = new Color(0xF1, 0xF5, 0xF9);
    private static final Color CHAT_BG = Color.WHITE;
    private static final Color BORDER_COLOR = new Color(0xE2, 0xE8, 0xF0);
    private static final Color INPUT_BORDER = new Color(0xCB, 0xD5, 0xE1);
    private static final Color SENT_BUBBLE_BG = new Color(0xDB, 0xEA, 0xFE);
    private static final Color SENT_BUBBLE_BORDER = new Color(0xBF, 0xDB, 0xFE);
    private static final Color RECV_BUBBLE_BG = new Color(0xF1, 0xF5, 0xF9);
    private static final Color RECV_BUBBLE_BORDER = new Color(0xE2, 0xE8, 0xF0);
    private static final Color ONLINE_GREEN = new Color(0x22, 0xC5, 0x5E);
    private static final Color ONLINE_GREEN_TEXT = new Color(0x16, 0xA3, 0x4A);
    private static final Color OFFLINE_RED = new Color(0xEF, 0x44, 0x44);
    private static final Color TEXT_DARK = new Color(0x0F, 0x17, 0x2A);
    private static final Color TEXT_MUTED = new Color(0x64, 0x74, 0x8B);
    private static final Color PLACEHOLDER_TEXT = new Color(0x94, 0xA3, 0xB8);
    private static final Color HEADER_MUTED = new Color(0xCB, 0xD5, 0xE1);

    // Notification pill colors
    private static final Color JOIN_BG = new Color(0xDC, 0xFC, 0xE7);
    private static final Color JOIN_BORDER = new Color(0xBB, 0xF7, 0xD0);
    private static final Color JOIN_FG = new Color(0x16, 0x65, 0x34);
    private static final Color LEAVE_BG = new Color(0xFE, 0xF3, 0xC7);
    private static final Color LEAVE_BORDER = new Color(0xFD, 0xE6, 0x8A);
    private static final Color LEAVE_FG = new Color(0x92, 0x40, 0x0E);
    private static final Color ERROR_BG = new Color(0xFE, 0xE2, 0xE2);
    private static final Color ERROR_BORDER = new Color(0xFE, 0xCA, 0xCA);
    private static final Color ERROR_FG = new Color(0x99, 0x1B, 0x1B);
    private static final Color INFO_BG = new Color(0xF1, 0xF5, 0xF9);
    private static final Color INFO_BORDER = new Color(0xCB, 0xD5, 0xE1);
    private static final Color INFO_FG = new Color(0x47, 0x55, 0x69);

    private static final Color[] AVATAR_COLORS = new Color[] {
        new Color(0x25, 0x63, 0xEB), // Blue
        new Color(0x16, 0xA3, 0x4A), // Green
        new Color(0x7C, 0x3A, 0xED), // Purple
        new Color(0xEA, 0x58, 0x0C), // Orange
        new Color(0x0D, 0x94, 0x88), // Teal
        new Color(0xDB, 0x27, 0x77), // Pink
        new Color(0x4F, 0x46, 0xE5), // Indigo
        new Color(0xD9, 0x77, 0x06)  // Amber
    };

    private static final String[] QUICK_EMOJIS = new String[] {
        "\uD83D\uDE00", "\uD83D\uDE0A", "\uD83D\uDE02", "\uD83D\uDE0D",
        "\uD83D\uDC4D", "\uD83D\uDC4B", "\uD83C\uDF89", "\u2665",
        "\uD83D\uDE4F", "\uD83D\uDD25", "\uD83D\uDE0E", "\uD83D\uDE22",
        "\u2605", "\u2713", "\u2615", "\u2600"
    };

    private static final Pattern CHAT_LINE_PATTERN = Pattern.compile("^\\[(\\d{2}:\\d{2}:\\d{2})\\]\\s+([^:]+):\\s*(.*)$");
    private static final String MESSAGE_PLACEHOLDER = "Write a message...";

    private final Font messageFont;
    private final Font boldFont = new Font("SansSerif", Font.BOLD, 13);
    private final Font smallFont = new Font("SansSerif", Font.PLAIN, 11);

    // Header widgets
    private final JLabel headerAvatarLabel = new JLabel();
    private final JLabel headerUserLabel = new JLabel("Not connected");
    private final StatusDot headerStatusDot = new StatusDot(ONLINE_GREEN, 8);
    private final JLabel headerStatusText = new JLabel("Online");
    private final RoundedButton disconnectButton = new RoundedButton(
            "Disconnect", new Color(0x2B, 0x42, 0x56), new Color(0x37, 0x52, 0x6A), Color.WHITE, 8);

    // Sidebar widgets
    private final JLabel onlineHeaderLabel = new JLabel("Online Users (0)");
    private final DefaultListModel<String> userListModel = new DefaultListModel<String>();
    private final JList<String> userList = new JList<String>(userListModel);

    // Sub-header widgets
    private final StatusDot subHeaderDot = new StatusDot(ONLINE_GREEN, 8);
    private final JLabel subHeaderCountLabel = new JLabel("0 online");
    private final JLabel subHeaderHostLabel = new JLabel();

    // Chat area
    private final MessagesPanel messagesPanel = new MessagesPanel();
    private final JScrollPane chatScrollPane;

    // Input bar widgets
    private final JButton emojiButton = new RoundedButton(
            "", new Color(0xF8, 0xFA, 0xFC), new Color(0xE2, 0xE8, 0xF0), TEXT_MUTED, 8);
    private final JTextField messageField;
    private final RoundedButton sendButton = new RoundedButton(
            "Send", PRIMARY_BLUE, PRIMARY_BLUE_HOVER, Color.WHITE, 10);

    // Footer status bar widgets
    private final StatusDot footerStatusDot = new StatusDot(ONLINE_GREEN, 8);
    private final JLabel footerStatusLabel = new JLabel("Connected to server");
    private final JLabel footerCountLabel = new JLabel("0 users online");

    private ChatConnection connection;
    private String username = "";
    private String serverHost = "localhost";
    private int serverPort = ChatServer.DEFAULT_PORT;
    private volatile boolean isConnected = false;

    public ChatClientGUI() {
        super("Real-Time Chat Application");
        this.messageFont = pickMessageFont(13);
        this.messageField = createPlaceholderField();
        this.chatScrollPane = createChatScrollPane();

        buildUI();
        wireEvents();
    }

    private static Font pickMessageFont(int size) {
        Font f = new Font("Segoe UI Symbol", Font.PLAIN, size);
        if (!"Segoe UI Symbol".equalsIgnoreCase(f.getFamily())) {
            f = new Font("SansSerif", Font.PLAIN, size);
        }
        return f;
    }

    private JTextField createPlaceholderField() {
        JTextField field = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && isEnabled()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(PLACEHOLDER_TEXT);
                    g2.setFont(getFont());
                    FontMetrics fm = g2.getFontMetrics();
                    int x = getInsets().left;
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(MESSAGE_PLACEHOLDER, x, y);
                    g2.dispose();
                }
            }
        };
        field.setFont(messageFont);
        field.setForeground(TEXT_DARK);
        field.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        field.setOpaque(false);
        return field;
    }

    private JScrollPane createChatScrollPane() {
        messagesPanel.setLayout(new BoxLayout(messagesPanel, BoxLayout.Y_AXIS));
        messagesPanel.setBackground(CHAT_BG);
        messagesPanel.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JScrollPane scroll = new JScrollPane(messagesPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(CHAT_BG);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private void buildUI() {
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(720, 480));
        setSize(940, 620);
        setLocationRelativeTo(null);
        getContentPane().setLayout(new BorderLayout());

        getContentPane().add(buildHeader(), BorderLayout.NORTH);

        JPanel centerContainer = new JPanel(new BorderLayout());
        centerContainer.add(buildSidebar(), BorderLayout.WEST);
        centerContainer.add(buildChatArea(), BorderLayout.CENTER);
        getContentPane().add(centerContainer, BorderLayout.CENTER);

        getContentPane().add(buildFooter(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(11, 18, 11, 18));

        // Left: logo + app title
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        left.add(new JLabel(new ChatLogoIcon(34)));

        JLabel title = new JLabel("Real-Time Chat Application");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 17));
        left.add(title);

        // Right: user badge + online status + disconnect button
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);

        JPanel userBadge = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        userBadge.setOpaque(false);
        userBadge.add(headerAvatarLabel);

        JPanel userText = new JPanel();
        userText.setOpaque(false);
        userText.setLayout(new BoxLayout(userText, BoxLayout.Y_AXIS));
        headerUserLabel.setForeground(Color.WHITE);
        headerUserLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        headerUserLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel statusLine = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        statusLine.setOpaque(false);
        statusLine.setAlignmentX(Component.LEFT_ALIGNMENT);
        statusLine.add(headerStatusDot);
        headerStatusText.setForeground(HEADER_MUTED);
        headerStatusText.setFont(new Font("SansSerif", Font.PLAIN, 11));
        statusLine.add(headerStatusText);

        userText.add(headerUserLabel);
        userText.add(statusLine);
        userBadge.add(userText);

        JPanel divider = new JPanel();
        divider.setBackground(new Color(0x33, 0x4E, 0x68));
        divider.setPreferredSize(new Dimension(1, 28));

        disconnectButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        disconnectButton.setPreferredSize(new Dimension(96, 32));

        right.add(userBadge);
        right.add(divider);
        right.add(disconnectButton);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 10));
        sidebar.setBackground(SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(228, 0));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER_COLOR),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)
        ));

        RoundedPanel banner = new RoundedPanel(PRIMARY_BLUE, PRIMARY_BLUE, 10, 0);
        banner.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 9));
        JLabel iconLabel = new JLabel(new UsersIcon(16, Color.WHITE));
        onlineHeaderLabel.setForeground(Color.WHITE);
        onlineHeaderLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        banner.add(iconLabel);
        banner.add(onlineHeaderLabel);

        userList.setBackground(SIDEBAR_BG);
        userList.setCellRenderer(new UserCellRenderer());
        userList.setSelectionBackground(new Color(0xE0, 0xEB, 0xFF));
        userList.setSelectionForeground(TEXT_DARK);
        userList.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));

        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setBorder(BorderFactory.createEmptyBorder());
        userScroll.getViewport().setBackground(SIDEBAR_BG);
        userScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        sidebar.add(banner, BorderLayout.NORTH);
        sidebar.add(userScroll, BorderLayout.CENTER);
        return sidebar;
    }

    private JPanel buildChatArea() {
        JPanel chatArea = new JPanel(new BorderLayout());
        chatArea.setBackground(CHAT_BG);

        // Sub-header (clearly labeled as Group Chat)
        JPanel subHeader = new JPanel(new BorderLayout());
        subHeader.setBackground(CHAT_BG);
        subHeader.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                BorderFactory.createEmptyBorder(10, 18, 10, 18)
        ));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(new JLabel(new AvatarIcon("G", PRIMARY_BLUE, 34)));

        JPanel roomInfo = new JPanel();
        roomInfo.setOpaque(false);
        roomInfo.setLayout(new BoxLayout(roomInfo, BoxLayout.Y_AXIS));
        JLabel roomTitle = new JLabel("Group Chat");
        roomTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
        roomTitle.setForeground(TEXT_DARK);
        roomTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel onlineRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        onlineRow.setOpaque(false);
        onlineRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        onlineRow.add(subHeaderDot);
        subHeaderCountLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        subHeaderCountLabel.setForeground(ONLINE_GREEN_TEXT);
        onlineRow.add(subHeaderCountLabel);

        roomInfo.add(roomTitle);
        roomInfo.add(onlineRow);
        left.add(roomInfo);

        subHeaderHostLabel.setFont(smallFont);
        subHeaderHostLabel.setForeground(TEXT_MUTED);

        subHeader.add(left, BorderLayout.WEST);
        subHeader.add(subHeaderHostLabel, BorderLayout.EAST);

        chatArea.add(subHeader, BorderLayout.NORTH);
        chatArea.add(chatScrollPane, BorderLayout.CENTER);
        chatArea.add(buildInputBar(), BorderLayout.SOUTH);
        return chatArea;
    }

    private JPanel buildInputBar() {
        JPanel outer = new JPanel(new BorderLayout(10, 0));
        outer.setBackground(CHAT_BG);
        outer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));

        emojiButton.setIcon(new EmojiFaceIcon(18, TEXT_MUTED));
        emojiButton.setPreferredSize(new Dimension(42, 42));
        emojiButton.setToolTipText("Insert symbol / emoji");
        ((RoundedButton) emojiButton).setStrokeColor(INPUT_BORDER);

        RoundedPanel fieldWrapper = new RoundedPanel(Color.WHITE, INPUT_BORDER, 10, 1);
        fieldWrapper.setLayout(new BorderLayout());
        fieldWrapper.add(messageField, BorderLayout.CENTER);

        sendButton.setIcon(new SendPlaneIcon(15, Color.WHITE));
        sendButton.setIconTextGap(7);
        sendButton.setFont(new Font("SansSerif", Font.BOLD, 13));
        sendButton.setPreferredSize(new Dimension(98, 42));

        outer.add(emojiButton, BorderLayout.WEST);
        outer.add(fieldWrapper, BorderLayout.CENTER);
        outer.add(sendButton, BorderLayout.EAST);
        return outer;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(NAVY);
        footer.setBorder(BorderFactory.createEmptyBorder(7, 18, 7, 18));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(footerStatusDot);

        footerStatusLabel.setForeground(ONLINE_GREEN);
        footerStatusLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        left.add(footerStatusLabel);

        JLabel sep = new JLabel("|");
        sep.setForeground(new Color(0x47, 0x55, 0x69));
        left.add(sep);

        JLabel usersIcon = new JLabel(new UsersIcon(13, HEADER_MUTED));
        left.add(usersIcon);

        footerCountLabel.setForeground(HEADER_MUTED);
        footerCountLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        left.add(footerCountLabel);

        JLabel tagline = new JLabel("Chat  \u2022  Connect  \u2022  Share");
        tagline.setForeground(new Color(0x94, 0xA3, 0xB8));
        tagline.setFont(new Font("SansSerif", Font.ITALIC, 11));

        footer.add(left, BorderLayout.WEST);
        footer.add(tagline, BorderLayout.EAST);
        return footer;
    }

    private void wireEvents() {
        ActionListener sendAction = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sendCurrentMessage();
            }
        };
        sendButton.addActionListener(sendAction);
        messageField.addActionListener(sendAction);

        emojiButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showEmojiPicker();
            }
        });

        disconnectButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                disconnectAndExit();
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnectAndExit();
            }
        });
    }

    private void showEmojiPicker() {
        if (!isConnected) {
            return;
        }
        final JPopupMenu popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createLineBorder(INPUT_BORDER));
        JPanel grid = new JPanel(new GridLayout(4, 4, 4, 4));
        grid.setBackground(Color.WHITE);
        grid.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        Font symbolFont = pickMessageFont(18);
        for (final String emoji : QUICK_EMOJIS) {
            JButton btn = new JButton(emoji);
            btn.setFont(symbolFont);
            btn.setFocusPainted(false);
            btn.setBackground(Color.WHITE);
            btn.setBorder(BorderFactory.createLineBorder(new Color(0xF1, 0xF5, 0xF9)));
            btn.setPreferredSize(new Dimension(38, 36));
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    int pos = messageField.getCaretPosition();
                    String current = messageField.getText();
                    String updated = current.substring(0, pos) + emoji + current.substring(pos);
                    messageField.setText(updated);
                    messageField.setCaretPosition(pos + emoji.length());
                    popup.setVisible(false);
                    messageField.requestFocusInWindow();
                }
            });
            grid.add(btn);
        }

        popup.add(grid);
        popup.show(emojiButton, 0, -popup.getPreferredSize().height - 4);
    }

    private boolean showConnectDialog(String defaultHost, int defaultPort) {
        final boolean[] succeeded = new boolean[] { false };
        final JDialog dialog = new JDialog((JFrame) null, "Connect to Chat Server", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);

        // Navy top banner
        JPanel banner = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 12));
        banner.setBackground(NAVY);
        banner.add(new JLabel(new ChatLogoIcon(28)));
        JLabel bannerTitle = new JLabel("Real-Time Chat Application");
        bannerTitle.setForeground(Color.WHITE);
        bannerTitle.setFont(new Font("SansSerif", Font.BOLD, 15));
        banner.add(bannerTitle);

        // Form body
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(18, 22, 10, 22));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        final JTextField hostField = new JTextField(defaultHost, 18);
        final JTextField portField = new JTextField(String.valueOf(defaultPort), 10);
        final JTextField nameField = new JTextField("", 18);
        Font inputFont = pickMessageFont(13);
        hostField.setFont(inputFont);
        portField.setFont(inputFont);
        nameField.setFont(inputFont);

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        form.add(labelBold("Server IP / Host"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        form.add(hostField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        form.add(labelBold("Port"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        form.add(portField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        form.add(labelBold("Username"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        form.add(nameField, gbc);

        final JLabel feedbackLabel = new JLabel(" ");
        feedbackLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        feedbackLabel.setForeground(ERROR_FG);
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        form.add(feedbackLabel, gbc);

        // Action buttons
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        buttons.setBackground(SIDEBAR_BG);
        buttons.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        final RoundedButton cancelBtn = new RoundedButton("Cancel", Color.WHITE, new Color(0xE2, 0xE8, 0xF0), TEXT_DARK, 8);
        cancelBtn.setStrokeColor(INPUT_BORDER);
        cancelBtn.setPreferredSize(new Dimension(88, 34));

        final RoundedButton connectBtn = new RoundedButton("Connect", PRIMARY_BLUE, PRIMARY_BLUE_HOVER, Color.WHITE, 8);
        connectBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
        connectBtn.setPreferredSize(new Dimension(98, 34));

        buttons.add(cancelBtn);
        buttons.add(connectBtn);

        ActionListener doConnect = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                final String host = hostField.getText().trim();
                final String portText = portField.getText().trim();
                final String desiredName = nameField.getText().trim();

                if (host.isEmpty() || desiredName.isEmpty()) {
                    feedbackLabel.setForeground(ERROR_FG);
                    feedbackLabel.setText("Server host and username are required.");
                    return;
                }

                final int port;
                try {
                    port = Integer.parseInt(portText);
                    if (port < 1 || port > 65535) {
                        throw new NumberFormatException();
                    }
                } catch (NumberFormatException ex) {
                    feedbackLabel.setForeground(ERROR_FG);
                    feedbackLabel.setText("Port must be a number between 1 and 65535.");
                    return;
                }

                // Connect off the Swing EDT using SwingWorker so the dialog never freezes
                connectBtn.setEnabled(false);
                cancelBtn.setEnabled(false);
                hostField.setEnabled(false);
                portField.setEnabled(false);
                nameField.setEnabled(false);
                feedbackLabel.setForeground(PRIMARY_BLUE);
                feedbackLabel.setText("Connecting to " + host + ":" + port + " ...");

                final ChatConnection attempt = new ChatConnection(createConnectionListener());
                new SwingWorker<String, Void>() {
                    @Override
                    protected String doInBackground() {
                        try {
                            return attempt.connectAndLogin(host, port, desiredName);
                        } catch (IOException ex) {
                            return "Could not connect: " + ex.getMessage();
                        }
                    }

                    @Override
                    protected void done() {
                        try {
                            String error = get();
                            if (error == null) {
                                connection = attempt;
                                serverHost = host;
                                serverPort = port;
                                username = attempt.getUsername();
                                isConnected = true;
                                succeeded[0] = true;
                                dialog.dispose();
                                return;
                            }
                            attempt.closeQuietly();
                            feedbackLabel.setForeground(ERROR_FG);
                            feedbackLabel.setText(error);
                        } catch (Exception ex) {
                            attempt.closeQuietly();
                            feedbackLabel.setForeground(ERROR_FG);
                            feedbackLabel.setText("Connection failed: " + ex.getMessage());
                        }
                        connectBtn.setEnabled(true);
                        cancelBtn.setEnabled(true);
                        hostField.setEnabled(true);
                        portField.setEnabled(true);
                        nameField.setEnabled(true);
                        nameField.requestFocusInWindow();
                    }
                }.execute();
            }
        };

        connectBtn.addActionListener(doConnect);
        nameField.addActionListener(doConnect);
        portField.addActionListener(doConnect);
        hostField.addActionListener(doConnect);

        cancelBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dialog.dispose();
            }
        });

        root.add(banner, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setLocationRelativeTo(null);
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                nameField.requestFocusInWindow();
            }
        });
        dialog.setVisible(true);
        return succeeded[0];
    }

    private JLabel labelBold(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 12));
        label.setForeground(TEXT_DARK);
        return label;
    }

    private ConnectionListener createConnectionListener() {
        return new ConnectionListener() {
            @Override
            public void onUserListUpdated(final List<String> users) {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        updateUserListUI(users);
                    }
                });
            }

            @Override
            public void onMessageReceived(final String line) {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        displayIncomingLine(line);
                    }
                });
            }

            @Override
            public void onDisconnected(final String reason, final boolean unexpected) {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        if (isConnected) {
                            isConnected = false;
                            if (unexpected) {
                                addSystemPill(reason, ERROR_BG, ERROR_BORDER, ERROR_FG);
                            }
                            setDisconnectedUI();
                        }
                    }
                });
            }
        };
    }

    private void onLoginSuccess() {
        setTitle("Real-Time Chat Application \u2014 " + username);
        headerAvatarLabel.setIcon(new AvatarIcon(username, colorForUser(username), 34));
        headerUserLabel.setText(username);
        headerStatusDot.setDotColor(ONLINE_GREEN);
        headerStatusText.setText("Online");
        subHeaderHostLabel.setText("Server: " + serverHost + ":" + serverPort);
        footerStatusDot.setDotColor(ONLINE_GREEN);
        footerStatusLabel.setForeground(ONLINE_GREEN);
        footerStatusLabel.setText("Connected to server (" + serverHost + ":" + serverPort + ")");
        setVisible(true);
        connection.startListening();
        messageField.requestFocusInWindow();
    }

    private void updateUserListUI(List<String> users) {
        userListModel.clear();
        for (String user : users) {
            userListModel.addElement(user);
        }
        int count = users.size();
        onlineHeaderLabel.setText("Online Users (" + count + ")");
        subHeaderCountLabel.setText(count + " online");
        footerCountLabel.setText(count + (count == 1 ? " user online" : " users online"));
    }

    private void displayIncomingLine(String line) {
        if (line.startsWith("[SERVER]")) {
            String notice = line.substring("[SERVER]".length()).trim();
            String lower = notice.toLowerCase();
            if (lower.contains("joined the chat")) {
                addSystemPill(notice, JOIN_BG, JOIN_BORDER, JOIN_FG);
            } else if (lower.contains("disconnected unexpectedly") || lower.contains("shutting down")) {
                addSystemPill(notice, ERROR_BG, ERROR_BORDER, ERROR_FG);
            } else if (lower.contains("left the chat")) {
                addSystemPill(notice, LEAVE_BG, LEAVE_BORDER, LEAVE_FG);
            } else {
                addSystemPill(notice, INFO_BG, INFO_BORDER, INFO_FG);
            }
            return;
        }

        Matcher m = CHAT_LINE_PATTERN.matcher(line);
        if (m.matches()) {
            String fullTime = m.group(1); // HH:mm:ss
            String shortTime = fullTime.substring(0, 5); // HH:mm
            String sender = m.group(2).trim();
            String body = m.group(3);
            boolean isSelf = sender.equals(username);
            addChatBubble(sender, body, shortTime, isSelf);
        } else {
            addSystemPill(line, INFO_BG, INFO_BORDER, INFO_FG);
        }
    }

    private void addSystemPill(String text, Color bg, Color border, Color fg) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 2));
        row.setOpaque(false);

        RoundedPanel pill = new RoundedPanel(bg, border, 14, 1);
        pill.setLayout(new BorderLayout());
        pill.setBorder(BorderFactory.createEmptyBorder(5, 14, 5, 14));

        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.PLAIN, 12));
        label.setForeground(fg);
        pill.add(label, BorderLayout.CENTER);

        row.add(pill);
        appendRow(row);
    }

    private void addChatBubble(String sender, String body, String time, boolean isSelf) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);

        Color avatarColor = colorForUser(sender);
        JLabel avatar = new JLabel(new AvatarIcon(sender, avatarColor, 34));
        avatar.setVerticalAlignment(SwingConstants.TOP);

        Color bubbleBg = isSelf ? SENT_BUBBLE_BG : RECV_BUBBLE_BG;
        Color bubbleBorder = isSelf ? SENT_BUBBLE_BORDER : RECV_BUBBLE_BORDER;

        RoundedPanel bubble = new RoundedPanel(bubbleBg, bubbleBorder, 14, 1);
        bubble.setLayout(new BorderLayout(0, 3));
        bubble.setBorder(BorderFactory.createEmptyBorder(8, 12, 7, 12));

        if (!isSelf) {
            JLabel senderLabel = new JLabel(sender);
            senderLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
            senderLabel.setForeground(avatarColor);
            bubble.add(senderLabel, BorderLayout.NORTH);
        }

        final JTextArea textArea = new JTextArea(body);
        textArea.setFont(messageFont);
        textArea.setForeground(TEXT_DARK);
        textArea.setEditable(false);
        textArea.setOpaque(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setBorder(BorderFactory.createEmptyBorder());
        bubble.add(textArea, BorderLayout.CENTER);

        JLabel timeLabel = new JLabel(time);
        timeLabel.setFont(new Font("SansSerif", Font.PLAIN, 10));
        timeLabel.setForeground(TEXT_MUTED);
        timeLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        bubble.add(timeLabel, BorderLayout.SOUTH);

        // Keep bubble width responsive and readable relative to viewport width
        int maxBubbleWidth = Math.max(220, Math.min(460, (int) (chatScrollPane.getViewport().getWidth() * 0.65)));
        textArea.setSize(new Dimension(maxBubbleWidth - 28, Short.MAX_VALUE));
        Dimension textPref = textArea.getPreferredSize();
        FontMetrics fm = textArea.getFontMetrics(messageFont);
        int singleLineW = fm.stringWidth(body) + 12;
        if (!isSelf) {
            FontMetrics sfm = getFontMetrics(new Font("SansSerif", Font.BOLD, 12));
            singleLineW = Math.max(singleLineW, sfm.stringWidth(sender) + 8);
        }
        int targetTextW = Math.min(Math.max(singleLineW, 56), maxBubbleWidth - 28);
        textArea.setSize(new Dimension(targetTextW, Short.MAX_VALUE));
        textPref = textArea.getPreferredSize();
        textArea.setPreferredSize(new Dimension(targetTextW, textPref.height));

        JPanel cluster = new JPanel(new FlowLayout(isSelf ? FlowLayout.RIGHT : FlowLayout.LEFT, 8, 0));
        cluster.setOpaque(false);
        if (isSelf) {
            cluster.add(bubble);
            cluster.add(avatar);
            row.add(cluster, BorderLayout.EAST);
        } else {
            cluster.add(avatar);
            cluster.add(bubble);
            row.add(cluster, BorderLayout.WEST);
        }

        appendRow(row);
    }

    private void appendRow(JPanel row) {
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height + 2));
        messagesPanel.add(row);
        messagesPanel.add(Box.createRigidArea(new Dimension(0, 8)));
        messagesPanel.revalidate();
        messagesPanel.repaint();
        scrollToBottom();
    }

    private void scrollToBottom() {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                JScrollBar bar = chatScrollPane.getVerticalScrollBar();
                bar.setValue(bar.getMaximum());
            }
        });
    }

    private void sendCurrentMessage() {
        if (!isConnected || connection == null) {
            return;
        }
        String text = messageField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        messageField.setText("");
        connection.send(text);

        if ("/quit".equalsIgnoreCase(text)) {
            isConnected = false;
            connection.closeQuietly();
            dispose();
            System.exit(0);
        }
    }

    private void disconnectAndExit() {
        if (isConnected && connection != null) {
            isConnected = false;
            connection.send("/quit");
            connection.closeQuietly();
        } else if (connection != null) {
            connection.closeQuietly();
        }
        dispose();
        System.exit(0);
    }

    private void setDisconnectedUI() {
        messageField.setEnabled(false);
        sendButton.setEnabled(false);
        emojiButton.setEnabled(false);
        disconnectButton.setText("Close");
        headerStatusDot.setDotColor(OFFLINE_RED);
        headerStatusText.setText("Offline");
        subHeaderDot.setDotColor(OFFLINE_RED);
        subHeaderCountLabel.setForeground(OFFLINE_RED);
        subHeaderCountLabel.setText("Disconnected");
        footerStatusDot.setDotColor(OFFLINE_RED);
        footerStatusLabel.setForeground(OFFLINE_RED);
        footerStatusLabel.setText("Disconnected from server");
        messageField.repaint();
    }

    private static Color colorForUser(String name) {
        if (name == null || name.isEmpty()) {
            return PRIMARY_BLUE;
        }
        String lower = name.toLowerCase();
        int hash = 5381;
        for (int i = 0; i < lower.length(); i++) {
            hash = ((hash << 5) + hash) ^ lower.charAt(i);
        }
        return AVATAR_COLORS[Math.abs(hash) % AVATAR_COLORS.length];
    }

    // ------------------------------------------------------------------
    // Separated Networking Layer (keeps all socket I/O off the Swing EDT)
    // ------------------------------------------------------------------

    private interface ConnectionListener {
        void onUserListUpdated(List<String> users);
        void onMessageReceived(String line);
        void onDisconnected(String reason, boolean unexpected);
    }

    private static class ChatConnection {
        private static final int CONNECT_TIMEOUT_MS = 5000;

        private final ConnectionListener listener;
        private final AtomicBoolean active = new AtomicBoolean(false);
        private Socket socket;
        private BufferedReader in;
        private PrintWriter out;
        private String username;

        ChatConnection(ConnectionListener listener) {
            this.listener = listener;
        }

        String getUsername() {
            return username;
        }

        String connectAndLogin(String host, int port, String desiredName) throws IOException {
            socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            while (true) {
                String line = in.readLine();
                if (line == null) {
                    return "Server closed the connection.";
                }
                if ("NAME_REQUEST".equals(line)) {
                    out.println(desiredName);
                } else if (line.startsWith("NAME_ERROR:")) {
                    return line.substring("NAME_ERROR:".length());
                } else if (line.startsWith("NAME_ACCEPTED:")) {
                    this.username = line.substring("NAME_ACCEPTED:".length());
                    active.set(true);
                    return null;
                }
            }
        }

        void startListening() {
            Thread receiver = new Thread(new Runnable() {
                @Override
                public void run() {
                    boolean unexpected = true;
                    String reason = "Disconnected from server.";
                    try {
                        String line;
                        while (active.get() && (line = in.readLine()) != null) {
                            if (line.startsWith("__USERS__:")) {
                                listener.onUserListUpdated(parseUsers(line.substring("__USERS__:".length())));
                            } else {
                                listener.onMessageReceived(line);
                            }
                        }
                        if (!active.get()) {
                            unexpected = false;
                        } else {
                            reason = "Lost connection to server.";
                        }
                    } catch (IOException e) {
                        if (!active.get()) {
                            unexpected = false;
                        } else {
                            reason = "Lost connection to server.";
                        }
                    } finally {
                        active.set(false);
                        closeQuietly();
                        listener.onDisconnected(reason, unexpected);
                    }
                }
            }, "GUIReceiverThread");
            receiver.setDaemon(true);
            receiver.start();
        }

        void send(String message) {
            if (out == null) {
                return;
            }
            synchronized (out) {
                out.println(message);
            }
        }

        void closeQuietly() {
            active.set(false);
            try {
                if (in != null) {
                    in.close();
                }
            } catch (IOException ignored) {
            }
            if (out != null) {
                out.close();
            }
            try {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException ignored) {
            }
        }

        private static List<String> parseUsers(String csv) {
            List<String> list = new ArrayList<String>();
            if (csv != null && !csv.trim().isEmpty()) {
                for (String u : csv.split(",")) {
                    String trimmed = u.trim();
                    if (!trimmed.isEmpty()) {
                        list.add(trimmed);
                    }
                }
            }
            return list;
        }
    }

    // ------------------------------------------------------------------
    // Custom Swing UI Components (pure Java 8 Swing, zero dependencies)
    // ------------------------------------------------------------------

    private static class MessagesPanel extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 20;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(40, visibleRect.height - 40);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private class UserCellRenderer implements ListCellRenderer<String> {
        @Override
        public Component getListCellRendererComponent(
                JList<? extends String> list,
                String value,
                int index,
                boolean isSelected,
                boolean cellHasFocus) {

            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
            row.setOpaque(true);
            row.setBackground(isSelected ? new Color(0xDB, 0xEA, 0xFE) : SIDEBAR_BG);

            JLabel avatar = new JLabel(new AvatarIcon(value, colorForUser(value), 34));
            row.add(avatar, BorderLayout.WEST);

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));

            String display = value.equals(username) ? value + " (you)" : value;
            JLabel nameLabel = new JLabel(display);
            nameLabel.setFont(boldFont);
            nameLabel.setForeground(TEXT_DARK);
            nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            statusRow.setOpaque(false);
            statusRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            statusRow.add(new StatusDot(ONLINE_GREEN, 7));
            JLabel statusText = new JLabel("Online");
            statusText.setFont(smallFont);
            statusText.setForeground(ONLINE_GREEN_TEXT);
            statusRow.add(statusText);

            text.add(nameLabel);
            text.add(statusRow);
            row.add(text, BorderLayout.CENTER);
            return row;
        }
    }

    private static class RoundedPanel extends JPanel {
        private final Color fillColor;
        private final Color borderColor;
        private final int radius;
        private final int strokeWidth;

        RoundedPanel(Color fillColor, Color borderColor, int radius, int strokeWidth) {
            this.fillColor = fillColor;
            this.borderColor = borderColor;
            this.radius = radius;
            this.strokeWidth = strokeWidth;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float inset = strokeWidth / 2f;
            RoundRectangle2D shape = new RoundRectangle2D.Float(
                    inset, inset, getWidth() - strokeWidth, getHeight() - strokeWidth, radius, radius);
            g2.setColor(fillColor);
            g2.fill(shape);
            if (strokeWidth > 0 && borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(strokeWidth));
                g2.draw(shape);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedButton extends JButton {
        private final Color normalBg;
        private final Color hoverBg;
        private final int radius;
        private Color strokeColor;
        private boolean hovered = false;

        RoundedButton(String text, Color normalBg, Color hoverBg, Color fg, int radius) {
            super(text);
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            this.radius = radius;
            setForeground(fg);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setStrokeColor(Color strokeColor) {
            this.strokeColor = strokeColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg = !isEnabled() ? PRIMARY_BLUE_DISABLED : (hovered || getModel().isPressed() ? hoverBg : normalBg);
            RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, radius, radius);
            g2.setColor(bg);
            g2.fill(shape);
            if (strokeColor != null) {
                g2.setColor(strokeColor);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(shape);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class StatusDot extends Component {
        private Color dotColor;
        private final int diameter;

        StatusDot(Color dotColor, int diameter) {
            this.dotColor = dotColor;
            this.diameter = diameter;
            setPreferredSize(new Dimension(diameter, diameter));
            setMinimumSize(new Dimension(diameter, diameter));
            setMaximumSize(new Dimension(diameter, diameter));
        }

        void setDotColor(Color color) {
            this.dotColor = color;
            repaint();
        }

        @Override
        public void paint(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(dotColor);
            g2.fill(new Ellipse2D.Float(0, 0, diameter, diameter));
            g2.dispose();
        }
    }

    private static class AvatarIcon implements Icon {
        private final String initial;
        private final Color color;
        private final int size;

        AvatarIcon(String name, Color color, int size) {
            String trimmed = name == null ? "?" : name.trim();
            this.initial = trimmed.isEmpty() ? "?" : trimmed.substring(0, 1).toUpperCase();
            this.color = color;
            this.size = size;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fill(new Ellipse2D.Float(x, y, size, size));

            g2.setColor(Color.WHITE);
            Font font = new Font("SansSerif", Font.BOLD, Math.max(12, size / 2));
            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics();
            int tx = x + (size - fm.stringWidth(initial)) / 2;
            int ty = y + (size - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(initial, tx, ty);
            g2.dispose();
        }
    }

    private static class ChatLogoIcon implements Icon {
        private final int size;

        ChatLogoIcon(int size) {
            this.size = size;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(PRIMARY_BLUE);
            int bw = size;
            int bh = (int) (size * 0.78);
            g2.fill(new RoundRectangle2D.Float(x, y, bw, bh, size * 0.45f, size * 0.45f));

            Path2D tail = new Path2D.Float();
            tail.moveTo(x + bw * 0.22, y + bh * 0.8);
            tail.lineTo(x + bw * 0.14, y + size * 0.96);
            tail.lineTo(x + bw * 0.44, y + bh * 0.85);
            tail.closePath();
            g2.fill(tail);

            g2.setColor(Color.WHITE);
            int dot = Math.max(3, size / 8);
            int dy = y + (bh - dot) / 2;
            int spacing = (int) (dot * 1.8);
            int startX = x + (bw - (dot + 2 * spacing)) / 2;
            for (int i = 0; i < 3; i++) {
                g2.fill(new Ellipse2D.Float(startX + i * spacing, dy, dot, dot));
            }
            g2.dispose();
        }
    }

    private static class UsersIcon implements Icon {
        private final int size;
        private final Color color;

        UsersIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            float hs = size * 0.36f;
            g2.fill(new Ellipse2D.Float(x + size * 0.16f, y + size * 0.12f, hs, hs));
            g2.fill(new RoundRectangle2D.Float(x + size * 0.04f, y + size * 0.54f, size * 0.6f, size * 0.38f, hs, hs));
            float hs2 = size * 0.28f;
            g2.fill(new Ellipse2D.Float(x + size * 0.6f, y + size * 0.22f, hs2, hs2));
            g2.fill(new RoundRectangle2D.Float(x + size * 0.6f, y + size * 0.58f, size * 0.36f, size * 0.3f, hs2, hs2));
            g2.dispose();
        }
    }

    private static class SendPlaneIcon implements Icon {
        private final int size;
        private final Color color;

        SendPlaneIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            Path2D plane = new Path2D.Float();
            plane.moveTo(x + size, y + size * 0.1);
            plane.lineTo(x, y + size * 0.45);
            plane.lineTo(x + size * 0.42, y + size * 0.58);
            plane.lineTo(x + size * 0.56, y + size * 0.96);
            plane.closePath();
            g2.fill(plane);
            g2.dispose();
        }
    }

    private static class EmojiFaceIcon implements Icon {
        private final int size;
        private final Color color;

        EmojiFaceIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new Ellipse2D.Float(x + 1, y + 1, size - 2, size - 2));
            g2.fill(new Ellipse2D.Float(x + size * 0.30f, y + size * 0.34f, 2.5f, 2.5f));
            g2.fill(new Ellipse2D.Float(x + size * 0.60f, y + size * 0.34f, 2.5f, 2.5f));
            g2.drawArc(x + (int) (size * 0.25f), y + (int) (size * 0.36f), (int) (size * 0.5f), (int) (size * 0.36f), 200, 140);
            g2.dispose();
        }
    }

    public static void main(final String[] args) {
        String defaultHost = args.length > 0 ? args[0] : "localhost";
        int defaultPort = ChatServer.DEFAULT_PORT;
        if (args.length > 1) {
            try {
                defaultPort = Integer.parseInt(args[1]);
            } catch (NumberFormatException ignored) {
            }
        }

        final String host = defaultHost;
        final int port = defaultPort;

        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception ignored) {
                }

                ChatClientGUI gui = new ChatClientGUI();
                if (!gui.showConnectDialog(host, port)) {
                    gui.dispose();
                    System.exit(0);
                    return;
                }
                gui.onLoginSuccess();
            }
        });
    }
}
