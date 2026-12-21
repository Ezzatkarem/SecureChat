# SecureChat — Project Report (IT431 Network Programming)

## 1. Overview

SecureChat is a secure multi-client chat application for a local area
network. Multiple users connect to one server over TLS-encrypted TCP
sockets and can chat in a public room, in private 1:1 conversations,
and in groups. The application also shows a live list of online users,
transfers files inside any conversation with progress bars, records and
sends voice messages from the microphone, sends video files, and can
discover the server on the LAN automatically using UDP multicast.

The project is written in pure Java 17 (JDK only, Maven build, Swing
GUI) with no third-party libraries.

## 2. Architecture

The system follows a client-server model:

- **Server (`ChatServer`)** opens an `SSLServerSocket` on port 5555.
  For every accepted connection it creates a `ClientHandler` running on
  its own thread (one-thread-per-client multithreading model). The
  server holds the shared state in thread-safe collections:
  `ConcurrentHashMap` for the online users and for the chat groups.
  It routes messages between clients; no client ever talks to another
  client directly.
- **Client (`ChatClient`)** opens an `SSLSocket` to the server, performs
  the TLS handshake, then runs a reader thread that parses incoming
  protocol lines and delivers them to the GUI through listener
  callbacks. The GUI (`ClientGUI`) is a Swing application and is the
  only part that touches the screen.
- **Discovery (`Discovery`)**: the server broadcasts the announcement
  `SECURECHAT|<port>` to the multicast group `230.0.0.1:4446` every two
  seconds. A client joins that group with a `MulticastSocket` and learns
  the server's IP address and port without any manual configuration.

```
 +---------+   TLS/TCP    +------------------+   TLS/TCP    +---------+
 | Client A| <==========> |      Server      | <==========> | Client B|
 +---------+              |  thread per conn |              +---------+
      ^                   |  users + groups  |                   ^
      |                   +------------------+                   |
      +--------- UDP multicast 230.0.0.1:4446 -------------------+
                  (server announces itself, clients listen)
```

## 3. Wire protocol

All messages are single UTF-8 text lines inside the TLS channel, with
fields separated by `|`. Usernames, group names, message text and file
bytes are Base64-encoded so any characters can be carried safely.

Client to server:

| Message | Meaning |
|---|---|
| `LOGIN\|<user>` | register a username |
| `MSG\|<text>` | public room message |
| `PRIV\|<target>\|<text>` | private 1:1 message |
| `GCREATE\|<group>\|<members>` | create a group |
| `GMSG\|<group>\|<text>` | group message |
| `FILE\|<scope>\|<name>\|<size>\|<kind>` then `FCHUNK\|<bytes>`... then `FEND` | file, voice or video transfer (scope = `ALL`, a user, or `#group`; kind = `file`, `voice`, `video`) |
| `LIST` / `LOGOUT` | request online list / disconnect |

Server to client: `OK`, `ERR`, `USERS`, `MSG`, `PRIV`, `GMSG`, `GNEW`,
`INFO`, `FILE`, `FCHUNK`, `FEND`.

Files are streamed in 16 KB chunks. The receiver counts the bytes it
gets against the announced size, and the sender counts what it has
sent, so both ends can draw a live progress bar.

The `kind` field rides on the same transfer, so a voice message or a
video uses exactly one code path for chunking and progress; the client
only decides how to present the finished bytes. The field is optional
on the wire, so a client that omits it is treated as a plain file.

## 4. Security (SSL/TLS)

The lecture's security goals are applied directly:

- **Keystore and certificate.** `scripts/generate-keys` runs `keytool`
  to create a 2048-bit RSA key pair with a self-signed certificate,
  stored in a JKS keystore (`keys/server.jks`). The certificate is then
  exported and imported into a client truststore (`keys/client.jks`).
  This mirrors the lecture's `keytool -genkey / -export / -import` flow.
- **Server side.** The server socket is an `SSLServerSocket` configured
  with the keystore through the standard
  `javax.net.ssl.keyStore` system properties, so every client connection
  negotiates TLS before any application data flows.
- **Client side.** The client uses an `SSLSocket` with the truststore,
  so it accepts only the course server's certificate. A connection
  without the trusted certificate is rejected during the handshake
  (`SSLHandshakeException`), which prevents man-in-the-middle attacks.
- **Confidentiality.** Because the whole session runs inside TLS,
  messages, usernames and transferred files are encrypted on the wire;
  a packet sniffer on the LAN sees only ciphertext.

For a production system the self-signed certificate would be replaced
by a certificate signed by a trusted Certificate Authority (CA), as
discussed in the lecture.

## 5. Course concepts mapping

| Requirement | Implementation |
|---|---|
| TCP sockets | `ServerSocket`/`Socket` via `SSLServerSocket`/`SSLSocket` |
| Multithreading | one `ClientHandler` thread per client + reader thread per client |
| Private & group chat | `PRIV`, `GCREATE`, `GMSG` routed by the server |
| Online users | server keeps the live map and broadcasts `USERS` on every change |
| File transfer | chunked `FILE`/`FCHUNK`/`FEND` with progress on both ends |
| Voice messages | `TargetDataLine` records 16 kHz / 16-bit / mono PCM into a WAV, sent as a `voice` transfer, played in the chat with `Clip` |
| Video messages | any video file sent as a `video` transfer; `Desktop.open` hands it to the system player |
| SSL with keystore | JKS keystore/truststore created with `keytool` |
| UDP | multicast server discovery |

## 6. Testing

Verified on JDK 17: the server was started with its keystore, then two
clients connected over TLS. The online-user list showed both users, a
public message, a private message and a group message were delivered to
the right clients, and a 300 KB file was transferred from one client to
the other and arrived byte-for-byte identical. A connection attempt
without the truststore failed during the TLS handshake, confirming that
only trusted clients can connect.

The media additions were tested the same way on JDK 17: a 37 KB WAV
voice message and an 11 KB MP4 were sent from one client to another in
the public room, in a private chat and as plain files, and each arrived
with the right kind, scope and byte-for-byte identical content (12 of
12 protocol checks passed). The Swing client was also driven on a
headless X server: both clients logged in, text, private messages,
voice and video bubbles rendered in the right tabs, and the sender saw
its own bubble. Recording and playback themselves need real audio
hardware and were verified only as far as the error path (a machine
with no microphone shows a clear message instead of crashing).

## 7. Screenshots

Captured from the running application (`docs/screenshots/`):

1. `gui-1-connect.png` - connect screen with the Find server on LAN button
2. `gui-3-final.png` - chat screen: online user list, Public and private
   tabs, a private message received from another client
3. `voice-and-video.png` - a voice message and a video received in the
   Public tab, each with Play and Save as
4. `ui-connect.png` and `ui-chat.png` - the redesigned interface: connect
   card, and the chat window with avatars, rounded bubbles and the icon
   composer

Still worth capturing for the final report: the group chat tab, the file
progress bar mid-transfer, and the server console with two clients
connected.
