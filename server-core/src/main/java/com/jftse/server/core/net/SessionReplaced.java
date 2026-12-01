package com.jftse.server.core.net;

import com.jftse.server.core.shared.packets.SMSGDisconnectMessage;

/**
 * Local change (web port, user 2026-11-29): closes a connection whose account logged in elsewhere.
 * A browser session first gets SMSG_DisconnectMessage result 1 so the page can say why; the native client is only closed
 * (its meaning of a non-zero result is not known, so nothing new is sent to it).
 */
public final class SessionReplaced {
    public static final byte RESULT_LOGGED_IN_ELSEWHERE = 1;

    private SessionReplaced() {
    }

    public static void close(Connection<?> connection) {
        if (connection == null)
            return;
        if (connection.isBrowserTransport()) {
            try {
                connection.sendTCP(SMSGDisconnectMessage.builder().result(RESULT_LOGGED_IN_ELSEWHERE).build())
                        .addListener(f -> connection.close());
                return;
            } catch (Exception ignored) {
            }
        }
        connection.close();
    }
}
