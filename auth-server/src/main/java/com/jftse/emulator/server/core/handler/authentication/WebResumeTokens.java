package com.jftse.emulator.server.core.handler.authentication;

import com.jftse.server.core.jdbc.JdbcUtil;

import javax.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Function;

/**
 * Local change (web port, user 2026-11-29): "remember this browser" so a page refresh does not ask for the password again.
 * One token per account (table webresume, DDL local/server-ddl-web-resume-20261129.sql): a login anywhere replaces it, so
 * a browser that was logged out by a newer login cannot come back on its own. Only the SHA-256 of the token is stored.
 * Browser transport only; the native client never sees any of this.
 */
public final class WebResumeTokens {
    public static final String RESUME_PREFIX = "browser-resume:";
    public static final String FORGET_PREFIX = "browser-forget:";
    public static final long LIFETIME_MS = 7L * 24 * 60 * 60 * 1000;
    private static final SecureRandom RANDOM = new SecureRandom();

    private WebResumeTokens() {
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** A new token for the account; the previous one stops working. */
    public static String issue(JdbcUtil jdbcUtil, long accountId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        long now = System.currentTimeMillis();
        jdbcUtil.execute(em -> {
            em.createNativeQuery("INSERT INTO webresume (accountId, tokenHash, expiresAt, updatedAt) VALUES (?1, ?2, ?3, ?4) " +
                            "ON DUPLICATE KEY UPDATE tokenHash = VALUES(tokenHash), expiresAt = VALUES(expiresAt), updatedAt = VALUES(updatedAt)")
                    .setParameter(1, accountId).setParameter(2, hash(token)).setParameter(3, now + LIFETIME_MS).setParameter(4, now)
                    .executeUpdate();
        });
        return token;
    }

    public static boolean valid(JdbcUtil jdbcUtil, long accountId, String token) {
        if (token == null || token.length() < 32 || token.length() > 128)
            return false;
        String expected = hash(token);
        long now = System.currentTimeMillis();
        List<?> rows = jdbcUtil.execute((Function<EntityManager, List<?>>) em -> em.createNativeQuery("SELECT tokenHash FROM webresume WHERE accountId = ?1 AND expiresAt > ?2")
                .setParameter(1, accountId).setParameter(2, now).getResultList());
        if (rows == null || rows.isEmpty())
            return false;
        return MessageDigest.isEqual(String.valueOf(rows.get(0)).getBytes(StandardCharsets.US_ASCII), expected.getBytes(StandardCharsets.US_ASCII));
    }

    /** Logout on that browser: its token goes (only when it is still the current one). */
    public static void forget(JdbcUtil jdbcUtil, long accountId, String token) {
        if (token == null || token.isEmpty())
            return;
        jdbcUtil.execute(em -> {
            em.createNativeQuery("DELETE FROM webresume WHERE accountId = ?1 AND tokenHash = ?2")
                    .setParameter(1, accountId).setParameter(2, hash(token)).executeUpdate();
        });
    }

    /** Any other login of the account (password or native client): an older remembered browser stops working. */
    public static void revoke(JdbcUtil jdbcUtil, long accountId) {
        jdbcUtil.execute(em -> {
            em.createNativeQuery("DELETE FROM webresume WHERE accountId = ?1").setParameter(1, accountId).executeUpdate();
        });
    }
}
