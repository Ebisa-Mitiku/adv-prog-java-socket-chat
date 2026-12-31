# Short Project Demonstration Script

Use this checklist when taking screenshots and recording or presenting your demo.

## Recommended Screenshots (`docs/screenshots/`)

1. **`01-server-startup.png`** — Server running with `Local access` and `LAN access` printed.
2. **`02-five-clients-connected.png`** — Server console + **5 or more** connected clients (GUI and/or CLI) showing join notifications and the `Online (5+)` sidebar.
3. **`03-realtime-messaging.png`** — Messages sent from different users appearing in real time on every client window with timestamps.
4. **`04-commands-and-leave.png`** — Using `/users`, `/help`, and a clean `/quit` leave notification.
5. **`05-unexpected-disconnect.png`** — Force-closing a client window/terminal (without `/quit`) showing `[SERVER] <user> left the chat (disconnected unexpectedly).` while all other users keep chatting.

## Live Demo Steps (3–5 minutes)

1. Start `ChatServer` and briefly explain `ServerSocket`, the thread-per-client loop, and `ConcurrentHashMap`.
2. Open **5+ clients** (a mix of `ChatClientGUI` and `ChatClient` works great to show they share the same protocol).
3. Try joining with a duplicate username to show validation.
4. Send messages back and forth in real time across clients.
5. Run `/users` and `/help`.
6. Exit one client cleanly with `/quit` and point out the leave notification and updated online count.
7. Force-close another client window/process and point out that the server catches the disconnect, notifies everyone else, and keeps running normally.
