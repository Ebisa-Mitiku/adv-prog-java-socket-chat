import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.text.BadLocationException;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/**
 * Java Swing GUI real-time chat client using TCP Socket and a background receiver thread.
 * Connects to the same ChatServer as the console ChatClient.
 *
 * Usage: java ChatClientGUI [host] [port]
 * Defaults: localhost 5000
 */
public class ChatClientGUI extends JFrame {
    private static final Color HEADER_BG = new Color(33, 47, 61);
    private static final Color HEADER_FG = Color.WHITE;
    private static final Color ACCENT = new Color(41, 128, 185);
    private static final Color SERVER_TEXT = new Color(110, 120, 130);
    private static final Color OWN_TEXT = new Color(21, 101, 192);
    private static final Color OTHER_TEXT = new Color(33, 37, 41);
    private static final Color ERROR_TEXT = new Color(192, 57, 43);
    private static final Color SIDEBAR_BG = new Color(245, 247, 250);

    private static final Color PLACEHOLDER_TEXT = new Color(145, 152, 161);
    private static final String MESSAGE_PLACEHOLDER = "Write a message...";

    private final JTextPane chatPane = new JTextPane();
    private final StyledDocument chatDoc;
    private final Style serverStyle;
    private final Style ownStyle;
    private final Style otherStyle;
    private final Style errorStyle;

    private final DefaultListModel<String> userListModel = new DefaultListModel<String>();
    private final JLabel onlineLabel = new JLabel("Online (0)");
    private final JLabel statusLabel = new JLabel();
    private final JTextField messageField = new JTextField() {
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
    private final JButton sendButton = new JButton("Send");
    private final JButton disconnectButton = new JButton("Disconnect");

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private String username;
    private final AtomicBoolean connected = new AtomicBoolean(false);

    public ChatClientGUI() {
        super("Real-Time Chat Application");
        this.chatDoc = chatPane.getStyledDocument();

        this.serverStyle = chatPane.addStyle("server", null);
        StyleConstants.setForeground(serverStyle, SERVER_TEXT);
        StyleConstants.setItalic(serverStyle, true);

        this.ownStyle = chatPane.addStyle("own", null);
        StyleConstants.setForeground(ownStyle, OWN_TEXT);
        StyleConstants.setBold(ownStyle, true);

        this.otherStyle = chatPane.addStyle("other", null);
        StyleConstants.setForeground(otherStyle, OTHER_TEXT);

        this.errorStyle = chatPane.addStyle("error", null);
        StyleConstants.setForeground(errorStyle, ERROR_TEXT);
        StyleConstants.setBold(errorStyle, true);

        buildUI();
        wireEvents();
    }

    private void buildUI() {
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(640, 440));
        setSize(760, 520);
        setLocationRelativeTo(null);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(HEADER_BG);
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JLabel titleLabel = new JLabel("Real-Time Chat Application");
        titleLabel.setForeground(HEADER_FG);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 16));

        statusLabel.setForeground(new Color(200, 214, 229));
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JPanel rightHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightHeader.setOpaque(false);
        rightHeader.add(statusLabel);

        disconnectButton.setFocusPainted(false);
        rightHeader.add(disconnectButton);

        header.add(titleLabel, BorderLayout.WEST);
        header.add(rightHeader, BorderLayout.EAST);

        // Chat area
        chatPane.setEditable(false);
        chatPane.setFont(new Font("SansSerif", Font.PLAIN, 13));
        chatPane.setMargin(new Insets(10, 12, 10, 12));
        JScrollPane chatScroll = new JScrollPane(chatPane);
        chatScroll.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(220, 224, 230)));

        // Online users sidebar
        JPanel sidebar = new JPanel(new BorderLayout(0, 6));
        sidebar.setPreferredSize(new Dimension(170, 0));
        sidebar.setBackground(SIDEBAR_BG);
        sidebar.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        onlineLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        onlineLabel.setForeground(HEADER_BG);

        JList<String> userList = new JList<String>(userListModel);
        userList.setBackground(Color.WHITE);
        userList.setFont(new Font("SansSerif", Font.PLAIN, 13));
        userList.setFixedCellHeight(24);
        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setBorder(BorderFactory.createLineBorder(new Color(220, 224, 230)));

        sidebar.add(onlineLabel, BorderLayout.NORTH);
        sidebar.add(userScroll, BorderLayout.CENTER);

        // Message input bar
        JPanel inputBar = new JPanel(new BorderLayout(8, 0));
        inputBar.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        inputBar.setBackground(new Color(248, 249, 250));

        messageField.setFont(new Font("SansSerif", Font.PLAIN, 13));
        messageField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 206, 214)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));

        sendButton.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        sendButton.setBackground(ACCENT);
        sendButton.setForeground(Color.WHITE);
        sendButton.setOpaque(true);
        sendButton.setBorderPainted(false);
        sendButton.setFocusPainted(false);
        sendButton.setFont(new Font("SansSerif", Font.BOLD, 13));
        sendButton.setPreferredSize(new Dimension(90, 34));

        inputBar.add(messageField, BorderLayout.CENTER);
        inputBar.add(sendButton, BorderLayout.EAST);

        // Assemble layout
        add(header, BorderLayout.NORTH);
        add(chatScroll, BorderLayout.CENTER);
        add(sidebar, BorderLayout.EAST);
        add(inputBar, BorderLayout.SOUTH);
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

    private boolean connectWithDialog(String defaultHost, int defaultPort) {
        String currentHost = defaultHost;
        String currentPort = String.valueOf(defaultPort);
        String currentName = "";

        while (true) {
            JTextField hostField = new JTextField(currentHost, 16);
            JTextField portField = new JTextField(currentPort, 8);
            JTextField nameField = new JTextField(currentName, 16);

            JPanel panel = new JPanel(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(4, 4, 4, 4);
            gbc.anchor = GridBagConstraints.WEST;

            gbc.gridx = 0; gbc.gridy = 0;
            panel.add(new JLabel("Server IP / Host:"), gbc);
            gbc.gridx = 1;
            panel.add(hostField, gbc);

            gbc.gridx = 0; gbc.gridy = 1;
            panel.add(new JLabel("Port:"), gbc);
            gbc.gridx = 1;
            panel.add(portField, gbc);

            gbc.gridx = 0; gbc.gridy = 2;
            panel.add(new JLabel("Username:"), gbc);
            gbc.gridx = 1;
            panel.add(nameField, gbc);

            int result = JOptionPane.showConfirmDialog(
                    null,
                    panel,
                    "Connect to Chat Server",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE
            );
            if (result != JOptionPane.OK_OPTION) {
                return false;
            }

            currentHost = hostField.getText().trim();
            currentPort = portField.getText().trim();
            currentName = nameField.getText().trim();

            if (currentHost.isEmpty() || currentName.isEmpty()) {
                JOptionPane.showMessageDialog(null, "Server host and username are required.", "Input Error", JOptionPane.WARNING_MESSAGE);
                continue;
            }

            int port;
            try {
                port = Integer.parseInt(currentPort);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(null, "Port must be a valid number.", "Input Error", JOptionPane.WARNING_MESSAGE);
                continue;
            }

            try {
                String errorMessage = attemptConnection(currentHost, port, currentName);
                if (errorMessage == null) {
                    setTitle("Real-Time Chat Application — " + username);
                    statusLabel.setText(username + " @ " + currentHost + ":" + port);
                    return true;
                }
                closeConnectionQuietly();
                JOptionPane.showMessageDialog(null, errorMessage, "Username Rejected", JOptionPane.WARNING_MESSAGE);
            } catch (IOException e) {
                closeConnectionQuietly();
                JOptionPane.showMessageDialog(
                        null,
                        "Could not connect to " + currentHost + ":" + port + "\n" + e.getMessage(),
                        "Connection Failed",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        }
    }

    private String attemptConnection(String host, int port, String desiredName) throws IOException {
        socket = new Socket(host, port);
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
                connected.set(true);
                return null;
            }
        }
    }

    private void startReceiverThread() {
        Thread receiver = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String line;
                    while (connected.get() && (line = in.readLine()) != null) {
                        if (line.startsWith("__USERS__:")) {
                            updateUserList(line.substring("__USERS__:".length()));
                        } else {
                            appendMessage(line);
                        }
                    }
                } catch (IOException e) {
                    if (connected.get()) {
                        appendStyledLine("[CLIENT] Lost connection to server.", errorStyle);
                    }
                } finally {
                    if (connected.getAndSet(false)) {
                        appendStyledLine("[CLIENT] Disconnected from server.", errorStyle);
                        disableInput();
                    }
                }
            }
        }, "GUIReceiverThread");
        receiver.setDaemon(true);
        receiver.start();
    }

    private void sendCurrentMessage() {
        if (!connected.get()) {
            return;
        }
        String text = messageField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        messageField.setText("");
        out.println(text);

        if ("/quit".equalsIgnoreCase(text)) {
            connected.set(false);
            disableInput();
            closeConnectionQuietly();
            dispose();
            System.exit(0);
        }
    }

    private void disconnectAndExit() {
        if (connected.getAndSet(false) && out != null) {
            out.println("/quit");
        }
        closeConnectionQuietly();
        dispose();
        System.exit(0);
    }

    private void updateUserList(final String csv) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                userListModel.clear();
                int count = 0;
                if (!csv.trim().isEmpty()) {
                    String[] users = csv.split(",");
                    for (String user : users) {
                        String trimmed = user.trim();
                        if (!trimmed.isEmpty()) {
                            String display = trimmed.equals(username) ? trimmed + " (you)" : trimmed;
                            userListModel.addElement(display);
                            count++;
                        }
                    }
                }
                onlineLabel.setText("Online (" + count + ")");
            }
        });
    }

    private void appendMessage(String line) {
        Style style = otherStyle;
        if (line.startsWith("[SERVER]")) {
            style = serverStyle;
        } else if (username != null && line.contains("] " + username + ": ")) {
            style = ownStyle;
        }
        appendStyledLine(line, style);
    }

    private void appendStyledLine(final String line, final Style style) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    chatDoc.insertString(chatDoc.getLength(), line + "\n", style);
                    chatPane.setCaretPosition(chatDoc.getLength());
                } catch (BadLocationException ignored) {
                    // Should not happen when inserting at document end
                }
            }
        });
    }

    private void disableInput() {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                messageField.setEnabled(false);
                sendButton.setEnabled(false);
                disconnectButton.setText("Close");
                statusLabel.setText("Disconnected");
            }
        });
    }

    private void closeConnectionQuietly() {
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
                if (!gui.connectWithDialog(host, port)) {
                    gui.dispose();
                    System.exit(0);
                    return;
                }
                gui.setVisible(true);
                gui.startReceiverThread();
                gui.messageField.requestFocusInWindow();
            }
        });
    }
}
