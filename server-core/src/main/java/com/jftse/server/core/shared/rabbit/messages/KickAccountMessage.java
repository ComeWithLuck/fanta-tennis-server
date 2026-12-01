package com.jftse.server.core.shared.rabbit.messages;

import com.jftse.server.core.rabbit.AbstractBaseMessage;
import lombok.*;

/**
 * Local change (web port, user 2026-11-29): a new login of an account that is already online replaces the old session.
 * The auth server publishes this to game.player.kick / chat.player.kick; every server drops that account's connections.
 */
@Getter
@Setter
@NoArgsConstructor
public class KickAccountMessage extends AbstractBaseMessage {
    private Long accountId;

    @Builder
    public KickAccountMessage(Long accountId) {
        this.accountId = accountId;
    }

    @Override
    public String getMessageType() {
        return "KICK_ACCOUNT";
    }
}
