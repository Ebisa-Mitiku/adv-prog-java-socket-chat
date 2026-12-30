import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Console (CLI) real-time chat client using TCP Socket and a background receiver thread.
 *
 * Usage: java ChatClient [host] [port]
 * Defaults: localhost 5000
 */
public class ChatClient {
    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = ChatServer.DEFAULT_PORT;

    private final String host;
    private final int port;
    private final AtomicBoolean running = new AtomicBoolean(true);

    public ChatClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public void start() {
        System.out.println("Connecting to chat server at " + host + ":" + port + " ...");

        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
             Scanner console = new Scanner(System.in)) {

            System.out.println("Connected!");

            // Step 1: Username handshake
            String username = completeHandshake(in, out, console);
            if (username == null) {
                System.out.println("Connection closed before joining.");
                return;
            }

            // Step 2: Start background thread to receive messages in real time
            Thread receiverThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        String serverLine;
                        while (running.get() && (serverLine = in.readLine()) != null) {
                            if (serverLine.startsWith("__USERS__:")) {
                                continue; // Live sidebar protocol message used by the Swing GUI
                            }
                            System.out.println(serverLine);
                        }
                    } catch (IOException e) {
                        if (running.get()) {
                            System.out.println("\n[CLIENT] Lost connection to server.");
                        }
                    } finally {
                        running.set(false);
                    }
                }
            }, "ClientReceiverThread");
            receiverThread.setDaemon(true);
            receiverThread.start();

            // Step 3: Main thread reads console input and sends messages
            while (running.get()) {
                if (!console.hasNextLine()) {
                    break;
                }
                String userInput = console.nextLine();
                if (!running.get()) {
                    break;
                }
                out.println(userInput);

                if ("/quit".equalsIgnoreCase(userInput.trim())) {
                    // Let the receiver thread finish reading the server's goodbye before closing
                    break;
                }
            }

            // Allow server goodbye/command responses to print before closing socket
            try {
                receiverThread.join(1000);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            running.set(false);

            System.out.println("Disconnected from chat server.");
        } catch (IOException e) {
            System.err.println("Could not connect to server at " + host + ":" + port + " (" + e.getMessage() + ")");
            System.err.println("Make sure ChatServer is running and the IP/port are correct.");
        }
    }

    private String completeHandshake(BufferedReader in, PrintWriter out, Scanner console) throws IOException {
        while (true) {
            String line = in.readLine();
            if (line == null) {
                return null;
            }
            if ("NAME_REQUEST".equals(line)) {
                System.out.print("Enter your username: ");
                System.out.flush();
                if (!console.hasNextLine()) {
                    return null;
                }
                out.println(console.nextLine());
            } else if (line.startsWith("NAME_ERROR:")) {
                System.out.println("[SERVER] " + line.substring("NAME_ERROR:".length()));
            } else if (line.startsWith("NAME_ACCEPTED:")) {
                return line.substring("NAME_ACCEPTED:".length());
            }
        }
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : DEFAULT_HOST;
        int port = DEFAULT_PORT;

        if (args.length > 1) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port '" + args[1] + "'. Using default " + DEFAULT_PORT + ".");
            }
        }

        new ChatClient(host, port).start();
    }
}
