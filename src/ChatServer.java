import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Step 1: Basic TCP/IP chat server using ServerSocket.
 * Accepts incoming connections and logs them with timestamps.
 * Multithreaded client handling will be added in Step 2.
 *
 * Usage: java ChatServer [port]
 * Default port: 5000
 */
public class ChatServer {
    public static final int DEFAULT_PORT = 5000;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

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
        // Gracefully close ServerSocket when stopped with Ctrl+C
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
                    log("Accepted connection from " + clientAddress);

                    // Temporary cleanup until ClientHandler threading is added in Step 2
                    clientSocket.close();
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

    public void log(String message) {
        System.out.println("[" + timestamp() + "] " + message);
    }

    public void shutdown() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        log("Shutting down server...");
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
