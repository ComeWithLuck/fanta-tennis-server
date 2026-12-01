package com.jftse.emulator.server.core.rabbit.handlers;

import com.jftse.emulator.server.core.manager.GameManager;
import com.jftse.server.core.net.SessionReplaced;
import com.jftse.server.core.rabbit.AbstractMessageHandler;
import com.jftse.server.core.rabbit.MessageHandlerRegistry;
import com.jftse.server.core.shared.rabbit.messages.KickAccountMessage;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/** Local change (web port, user 2026-11-29): the account logged in elsewhere, so its session here ends. */
@Service
@Log4j2
public class KickAccountHandler extends AbstractMessageHandler<KickAccountMessage> {
    @Autowired
    private GameManager gameManager;

    @Override
    public void register(MessageHandlerRegistry registry) {
        registry.register("KICK_ACCOUNT", this);
    }

    @Override
    public void handle(KickAccountMessage message) {
        if (message.getAccountId() == null)
            return;
        gameManager.getClients().forEach(client -> {
            if (message.getAccountId().equals(client.getAccountId()) && client.getConnection() != null) {
                log.info("Account ID {} logged in elsewhere: closing its session", message.getAccountId());
                SessionReplaced.close(client.getConnection());
            }
        });
    }
}
