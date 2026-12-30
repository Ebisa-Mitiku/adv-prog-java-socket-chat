import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Multi-threaded TCP/IP chat server using ServerSocket.
 * Supports multiple simultaneous clients, real-time broadcasting,
 * join/leave notifications, and safe handling of unexpected disconnects.
 *
 * Usage: java ChatServer [port]
 * Default port: 5000
 */
public class ChatServer {
    public static final int DEFAULT_PORT = 5000;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    // Maps lowercase username -> ClientHandler for atomic duplicate checks
    private final ConcurrentHashMap<String, ClientHandler> clients = new ConcurrentHashMap<String, ClientHandler>();
    private final int port;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private ServerSocket serverSocket;

    public ChatServer(int port) {
        this.port = port;
    }

    public static String timestamp() {
        return LocalTime.now().format(TIME_FORMAT);
    }

    public void start() {
        // Gracefully notify clients if server is stopped with Ctrl+C
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() {
                shutdown();
            }
        }, "ServerShutdownHook"));

        try {
            serverSocket = new ServerSocket(port);
            log("Chat Server started on port " + port + ".");
            printNetworkHint();
            log("Waiting for client connections...");

            while (running.get()) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    String clientAddress = clientSocket.getRemoteSocketAddress().toString();
                    log("Incoming connection from " + clientAddress);

                    ClientHandler handler = new ClientHandler(clientSocket, this);
                    Thread clientThread = new Thread(handler, "ClientHandler-" + clientAddress);
                    clientThread.start();
                } catch (SocketException e) {
                    if (running.get()) {
                        log("Socket error while accepting client: " + e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            log("Failed to start server on port " + port + ": " + e.getMessage());
        } finally {
            shutdown();
        }
    }

    /**
     * Atomically registers a client username if it is not already taken (case-insensitive).
     */
    public boolean registerClient(String username, ClientHandler handler) {
        String key = username.toLowerCase();
        return clients.putIfAbsent(key, handler) == null;
    }

    /**
     * Removes a client handler only if it is the current owner of that username.
     */
    public boolean removeClient(String username, ClientHandler handler) {
        if (username == null) {
            return false;
        }
        return clients.remove(username.toLowerCase(), handler);
    }

    /**
     * Returns a sorted snapshot of active display usernames.
     */
    public List<String> getActiveUsernames() {
        List<String> names = new ArrayList<String>();
        for (ClientHandler handler : clients.values()) {
            String name = handler.getUsername();
            if (name != null) {
                names.add(name);
            }
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public int getClientCount() {
        return clients.size();
    }

    /**
     * Broadcasts a message line to all registered clients.
     */
    public void broadcast(String message) {
        for (ClientHandler handler : clients.values()) {
            handler.sendMessage(message);
        }
    }

    /**
     * Broadcasts the live online user list to all clients (consumed silently by GUI).
     */
    public void broadcastUserList() {
        List<String> names = getActiveUsernames();
        StringBuilder sb = new StringBuilder("__USERS__:");
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(names.get(i));
        }
        broadcast(sb.toString());
    }

    public void log(String message) {
        System.out.println("[" + timestamp() + "] " + message);
    }

    public void shutdown() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        log("Shutting down server...");
        broadcast("[SERVER] Server is shutting down. You have been disconnected.");
        for (ClientHandler handler : clients.values()) {
            handler.closeQuietly();
        }
        clients.clear();
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
                // Closing during shutdown
            }
        }
        log("Server stopped.");
    }

    private void printNetworkHint() {
        try {
            InetAddress localHost = InetAddress.getLocalHost();
            log("Local access: localhost:" + port);
            log("LAN access:   " + localHost.getHostAddress() + ":" + port);
        } catch (IOException ignored) {
            log("Local access: localhost:" + port);
        }
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
                if (port < 1 || port > 65535) {
                    System.err.println("Port must be between 1 and 65535. Using default " + DEFAULT_PORT + ".");
                    port = DEFAULT_PORT;
                }
            } catch (NumberFormatException e) {
                System.err.println("Invalid port '" + args[0] + "'. Using default " + DEFAULT_PORT + ".");
            }
        }
        new ChatServer(port).start();
    }
}
