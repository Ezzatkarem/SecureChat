# SecureChat

SecureChat is a multi-client chat application for a local network (LAN), written in Java for the IT431 Network Programming course. A TLS server accepts many clients at the same time and gives each one its own thread, and every client gets a Swing window with public, private and group conversations, file transfer, and voice and video messages. The project uses only the JDK: no third-party libraries.

## Features

- TLS (SSL) connection between every client and the server, with one thread per client on the server.
- Username sign-in, a public room, 1:1 private chats and group chats.
- Live list of online users.
- File transfer inside the chat, with a progress bar on both sides.
- Voice messages recorded from the microphone and played inside the chat.
- Video messages (mp4, mov, avi, mkv, webm) that the other side plays inside the chat.
- Automatic server discovery on the LAN with UDP multicast ("Find server on LAN").
- Swing GUI with a hand-made dark theme: room header, user sidebar with avatars, message bubbles, and an icon composer.

## Requirements

- Java 17 or newer (a JDK, with `javac` on the PATH).

## How to run

The TLS keys are generated automatically on the first run, so you do not need to create them.

Windows:

```
scripts\run-server.bat
scripts\run-client.bat
```

Linux / macOS:

```
./scripts/run-server.sh
./scripts/run-client.sh
```

The server listens on port 5555. Start the server first, then start one client per user.

## Connecting from a second machine

Both machines have to be on the same network. Start the server on the first machine, and allow it through the firewall if the system asks. On the second machine start a client, then either press "Find server on LAN" or type the server's IPv4 address (from `ipconfig` on Windows or `ifconfig` on Linux), enter a username, and press Connect.

## Module layout

- `src/main/java/com/securechat/common` - code shared by both sides.
  - `Protocol` - the line-based message format used for every request and response.
  - `Keys` - loads the TLS keystore and truststore and creates them on first run if they are missing.
- `src/main/java/com/securechat/server` - the server side.
  - `ChatServer` - opens the TLS server socket and starts a thread for each client.
  - `ClientHandler` - reads one client's messages and routes chat, file and media traffic.
- `src/main/java/com/securechat/client` - the client side.
  - `ClientGUI`, `ConnectScreen`, `ChatHeader`, `Sidebar`, `ChatPanel`, `Composer`, `Theme`, `Ui`, `Icons` - the Swing window.
  - `ChatClient` - the TLS connection to the server.
  - `Discovery` - UDP multicast server discovery.
  - `MediaFiles`, `VoiceRecorder`, `AudioPlayer`, `VideoPlayer` - voice and video messages.
- `scripts/` - start scripts for Windows (`.bat`) and for Linux/macOS (`.sh`).
- `pom.xml` - Maven build file. Maven is optional; the scripts compile with `javac`.

## Team

- Ezzat Karem Medhat - Look (UI/UX)
- Ahmed Bayomi Hashem - Server and protocol
- Marwan Ragab Mohammed - Window
- Abdelrahim Osama - Conversation
- Abdelrahman Ahmed Gaber - Connection and transfer

## Security note

Traffic between each client and the server is protected with TLS, using a self-signed certificate that is generated on the first run. The server can read and route the messages it relays, so this is client-to-server protection, not end-to-end encryption between two users. A self-signed certificate is fine for coursework on a local network. The generated keys stay on the machine that created them and are not part of this repository.
