package com.securechat.common;

import java.util.Base64;

/**
 * Wire protocol shared by server and client.
 *
 * All messages are single UTF-8 text lines over the TLS socket.
 * Fields are separated by the pipe character '|'.
 * Base64 is used for usernames, group names, message text and file bytes,
 * so any character (including '|' and newlines) travels safely.
 *
 * Client -> Server:
 *   LOGIN|<b64 username>
 *   MSG|<b64 text>                          public room message
 *   PRIV|<b64 target user>|<b64 text>       private 1:1 message
 *   GCREATE|<b64 group name>|<b64 member1,member2,...>
 *   GMSG|<b64 group>|<b64 text>             group message
 *   GADD|<b64 group>|<b64 user>             add an online user to an existing group
 *   FILE|<b64 scope>|<b64 filename>|<size>|<kind>
 *                                           start a transfer (scope = ALL, a user, or #group,
 *                                           kind = file | voice | video)
 *   FCHUNK|<b64 bytes>                      one chunk of the file body
 *   FEND                                    finish file transfer
 *   LIST                                    ask for the online user list
 *   LOGOUT
 *
 * Server -> Client:
 *   OK|LOGIN|<b64 username>                 login accepted
 *   ERR|<b64 text>
 *   USERS|<b64 csv of online users>
 *   MSG|<b64 from>|<b64 text>
 *   PRIV|<b64 from>|<b64 text>
 *   GMSG|<b64 group>|<b64 from>|<b64 text>
 *   GNEW|<b64 group>|<b64 csv members>      you were added to a group
 *   GINFO|<b64 group>|<b64 text>            system line inside one group
 *   FILE|<b64 from>|<b64 scope>|<b64 filename>|<size>|<kind>
 *   FCHUNK|<b64 bytes>
 *   FEND|<b64 from>|<b64 filename>
 *   INFO|<b64 text>                         join/leave notices
 *
 * The trailing kind field is optional on the wire: an old client that sends
 * FILE with four fields is treated as a plain file transfer.
 */
public final class Protocol {

    private Protocol() {}

    /** Media kind carried by a FILE transfer. */
    public static final String KIND_FILE = "file";
    public static final String KIND_VOICE = "voice";
    public static final String KIND_VIDEO = "video";

    public static String b64(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public static String unb64(String s) {
        return new String(Base64.getDecoder().decode(s), java.nio.charset.StandardCharsets.UTF_8);
    }

    public static String b64bytes(byte[] b, int len) {
        return Base64.getEncoder().encodeToString(java.util.Arrays.copyOf(b, len));
    }

    public static byte[] unb64bytes(String s) {
        return Base64.getDecoder().decode(s);
    }

    /** Keeps a client-supplied kind to the three values the client understands. */
    public static String kind(String raw) {
        if (KIND_VOICE.equals(raw) || KIND_VIDEO.equals(raw)) return raw;
        return KIND_FILE;
    }

    /** Default TCP/TLS port the server listens on. */
    public static final int DEFAULT_PORT = 5555;

    /** Multicast group/port used for LAN server discovery. */
    public static final String DISCOVERY_GROUP = "230.0.0.1";
    public static final int DISCOVERY_PORT = 4446;
    public static final String DISCOVERY_MAGIC = "SECURECHAT";
}
