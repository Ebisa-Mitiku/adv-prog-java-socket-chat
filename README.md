# Real-Time Chat Application (Java Socket Programming)

A multi-threaded client-server real-time chat application built with **Java TCP/IP Sockets** (`ServerSocket` and `Socket`) and **Java Threads**. It includes both a **console (CLI) client** and a **Java Swing GUI client** connected to the same server.

---

## Assignment Requirements Checklist

| Requirement | Implementation |
| --- | --- |
| Chat server using `ServerSocket` | [`src/ChatServer.java`](src/ChatServer.java) |
| Chat client using `Socket` | [`src/ChatClient.java`](src/ChatClient.java) & [`src/ChatClientGUI.java`](src/ChatClientGUI.java) |
| Multiple simultaneous users (min. 5) | Tested with 6+ concurrent connections |
| Real-time send & receive | Dedicated receiver `Thread` per client + broadcast registry |
| Multithreading using Java Threads | Thread-per-client model in [`src/ClientHandler.java`](src/ClientHandler.java) |
| Join / leave notifications | Broadcast `[SERVER]` messages on join, `/quit`, and disconnect |
| Unexpected disconnect handling | `try/catch/finally` cleanup, socket close, registry removal, alert broadcast |

---

## Project Structure

```text
.
├── .gitignore
├── README.md
├── docs/
│   ├── DEMO_SCRIPT.md          # Checklist for presentation & screenshots
│   └── screenshots/            # Save screenshots of the running app here
└── src/
    ├── ChatServer.java         # ServerSocket listener & thread-safe client registry
    ├── ClientHandler.java      # Runnable thread managing one connected client
    ├── ChatClient.java         # Console (CLI) chat client
    └── ChatClientGUI.java      # Java Swing desktop GUI chat client
```

---

## Compile & Run

### 1. Compile

From the project root directory:

```bash
javac --release 8 -d out src/ChatServer.java src/ClientHandler.java src/ChatClient.java src/ChatClientGUI.java
```

> **Note:** `--release 8` ensures compatibility with both **Java 8 JRE** and newer JDKs (such as JDK 25).

### 2. Start the Server

```bash
java -cp out ChatServer
```

To use a custom port (default is `5000`):

```bash
java -cp out ChatServer 6000
```

The server prints both the `localhost` address and your machine's **LAN IP address** for connecting other computers on the same local network.

### 3. Start Clients (open 5+ terminals/windows)

**Swing GUI Client:**
```bash
java -cp out ChatClientGUI
```
*(Optional args: `java -cp out ChatClientGUI <server-ip> <port>`)*

**Console (CLI) Client:**
```bash
java -cp out ChatClient
```
*(Optional args: `java -cp out ChatClient <server-ip> <port>`)*

### 4. Connecting Over a Local Network (LAN)

1. Run `ChatServer` on the host computer and note the printed **LAN access** IP (e.g., `192.168.1.10:5000`).
2. Allow TCP port `5000` (or your chosen port) through Windows Firewall if prompted.
3. On other computers connected to the same Wi-Fi/LAN, run `ChatClientGUI` or `ChatClient` with that IP and port.

---

## Supported Commands

| Command | Description |
| --- | --- |
| `/users` | List all currently online users |
| `/help` | Show available commands |
| `/quit` | Disconnect cleanly from the chat |

---

## Verification Summary

- Clean full rebuild with `javac --release 8` passed for all 4 source files.
- Automated 6-client smoke test verified concurrent connections, duplicate/invalid username rejection, real-time broadcasting, `/users`, `/help`, clean `/quit`, and unexpected disconnect recovery.
- Verified `ChatClient` CLI end-to-end messaging and clean exit against `ChatServer`.

---

## Deliverables

- **Source code:** All `.java` files inside [`src/`](src/)
- **Screenshots:** Place captured screenshots in [`docs/screenshots/`](docs/screenshots/)
- **Demo guide:** See [`docs/DEMO_SCRIPT.md`](docs/DEMO_SCRIPT.md)
