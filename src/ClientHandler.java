import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Handles communication with a single connected chat client on its own thread.
 *
 * Line-based UTF-8 protocol:
 *   Server -> Client:
 *     NAME_REQUEST          - prompts client to send a username
 *     NAME_ERROR:<reason>   - tells client why the username was rejected
 *     NAME_ACCEPTED:<name>  - confirms registration with final username
 *     __USERS__:<u1,u2,...> - live online user list update (used by GUI)
 *     [SERVER] ...          - system notifications and command responses
 *     [HH:mm:ss] <user>: <msg> - regular chat message
 *
 *   Client -> Server:
 *     /quit  - clean disconnect
 *     /users - list currently online users
 *     /help  - show available commands
 *     <text> - broadcast message to all clients
 */
public class ClientHandler implements Runnable {
    private static final int MAX_USERNAME_LENGTH = 20;

    private final Socket socket;
    private final ChatServer server;
    private final String remoteAddress;

    private BufferedReader in;
    private PrintWriter out;
    private volatile String username;
    private boolean cleanExit = false;

    public ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
        this.remoteAddress = socket.getRemoteSocketAddress().toString();
    }

    public String getUsername() {
        return username;
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            if (!negotiateUsername()) {
                return;
            }

            String joinMessage = "[SERVER] " + username + " joined the chat. (Online: " + server.getClientCount() + ")";
            server.log(username + " (" + remoteAddress + ") joined. Online: " + server.getClientCount());
            sendMessage("[SERVER] Welcome, " + username + "! Type /help for commands or /quit to leave.");
            server.broadcast(joinMessage);
            server.broadcastUserList();

            String line;
            while ((line = in.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }

                if ("/quit".equalsIgnoreCase(trimmed)) {
                    cleanExit = true;
                    sendMessage("[SERVER] Goodbye, " + username + "!");
                    break;
                } else if ("/users".equalsIgnoreCase(trimmed)) {
                    sendOnlineUsers();
                } else if ("/help".equalsIgnoreCase(trimmed)) {
                    sendMessage("[SERVER] Commands: /users (list online users), /help (show commands), /quit (leave chat)");
                } else {
                    String formatted = "[" + ChatServer.timestamp() + "] " + username + ": " + trimmed;
                    server.log(username + ": " + trimmed);
                    server.broadcast(formatted);
                }
            }
        } catch (IOException e) {
            if (username != null) {
                server.log("Connection lost with " + username + " (" + remoteAddress + "): " + e.getMessage());
            } else {
                server.log("Client " + remoteAddress + " disconnected before login: " + e.getMessage());
            }
        } finally {
            cleanup();
        }
    }

    private boolean negotiateUsername() throws IOException {
        while (true) {
            sendMessage("NAME_REQUEST");
            String candidate = in.readLine();
            if (candidate == null) {
                return false;
            }

            String trimmed = candidate.trim();
            if (trimmed.isEmpty() || trimmed.length() > MAX_USERNAME_LENGTH) {
                sendMessage("NAME_ERROR:Username must be 1 to " + MAX_USERNAME_LENGTH + " characters.");
                continue;
            }
            if (trimmed.indexOf(',') >= 0 || trimmed.indexOf(':') >= 0) {
                sendMessage("NAME_ERROR:Username cannot contain commas (,) or colons (:).");
                continue;
            }
            if (trimmed.equalsIgnoreCase("SERVER")) {
                sendMessage("NAME_ERROR:Username 'SERVER' is reserved.");
                continue;
            }

            this.username = trimmed;
            if (server.registerClient(trimmed, this)) {
                sendMessage("NAME_ACCEPTED:" + trimmed);
                return true;
            } else {
                this.username = null;
                sendMessage("NAME_ERROR:Username '" + trimmed + "' is already taken. Please choose another.");
            }
        }
    }

    private void sendOnlineUsers() {
        List<String> users = server.getActiveUsernames();
        StringBuilder sb = new StringBuilder("[SERVER] Online users (" + users.size() + "): ");
        for (int i = 0; i < users.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(users.get(i));
        }
        sendMessage(sb.toString());
    }

    /**
     * Thread-safe message send to this client's socket stream.
     */
    public void sendMessage(String message) {
        if (out == null) {
            return;
        }
        synchronized (out) {
            out.println(message);
        }
    }

    private void cleanup() {
        boolean wasRegistered = server.removeClient(username, this);
        closeQuietly();

        if (wasRegistered && username != null) {
            String reason = cleanExit ? "left the chat." : "left the chat (disconnected unexpectedly).";
            String leaveMessage = "[SERVER] " + username + " " + reason + " (Online: " + server.getClientCount() + ")";
            server.log(username + " " + reason + " Online: " + server.getClientCount());
            server.broadcast(leaveMessage);
            server.broadcastUserList();
        }
    }

    public void closeQuietly() {
        try {
            if (in != null) {
                in.close();
            }
        } catch (IOException ignored) {
            // Safe to ignore during cleanup
        }
        if (out != null) {
            out.close();
        }
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
            // Safe to ignore during cleanup
        }
    }
}
