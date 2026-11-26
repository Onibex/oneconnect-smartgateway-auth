/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.domain.auth.service;

import com.onibex.builder.auth.domain.auth.config.SecurityPolicyProperties;
import com.onibex.builder.auth.domain.auth.entity.RefreshToken;
import com.onibex.builder.auth.domain.auth.entity.User;
import com.onibex.builder.auth.domain.auth.exception.InvalidRefreshTokenException;
import com.onibex.builder.auth.domain.auth.repository.RefreshTokenRepository;
import com.onibex.builder.auth.domain.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Opaque, rotating refresh tokens (SOC2 MC.98): absolute session limit, idle limit,
 * reuse detection and revocation.
 */
@Service
public class RefreshTokenService {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);
    // Parallel refreshes from several browser tabs may present the same token within this window
    private static final long REUSE_GRACE_MS = 10_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final UserRepository userRepository;
    private final SecurityPolicyProperties properties;

    public RefreshTokenService(RefreshTokenRepository repository, UserRepository userRepository,
                               SecurityPolicyProperties properties) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.properties = properties;
    }

    public record Rotation(User user, String refreshToken) {
    }

    /** Starts a new session for the user and returns the raw refresh token. */
    @Transactional
    public String issue(User user) {
        Date now = new Date();
        repository.deleteBySessionStartedAtBefore(new Date(now.getTime() - sessionMaxMs() - 86_400_000L));
        String raw = newRawToken();
        repository.save(new RefreshToken(hash(raw), user.getId(), UUID.randomUUID().toString(),
                user.getTokenVersion(), now));
        return raw;
    }

    /** Validates the refresh token and replaces it with a new one of the same session. */
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public Rotation rotate(String raw) {
        RefreshToken token = repository.findByTokenHash(hash(raw))
                .orElseThrow(() -> new InvalidRefreshTokenException("Unknown refresh token"));
        long now = System.currentTimeMillis();

        if (token.getRevokedAt() != null) {
            throw new InvalidRefreshTokenException("Refresh token revoked");
        }
        if (token.getUsedAt() != null) {
            if (now - token.getUsedAt().getTime() > REUSE_GRACE_MS) {
                log.warn("Refresh token reuse detected userId={} family={}; session revoked",
                        token.getUserId(), token.getFamilyId());
                revokeFamily(token.getFamilyId());
            }
            throw new InvalidRefreshTokenException("Refresh token already used");
        }
        if (now - token.getSessionStartedAt().getTime() > sessionMaxMs()) {
            revokeFamily(token.getFamilyId());
            throw new InvalidRefreshTokenException("Session expired");
        }
        if (now - token.getCreatedAt().getTime() > sessionIdleMs()) {
            revokeFamily(token.getFamilyId());
            throw new InvalidRefreshTokenException("Session idle timeout");
        }
        User user = userRepository.findById(token.getUserId()).orElse(null);
        if (user == null || user.getTokenVersion() != token.getTokenVersion()) {
            revokeFamily(token.getFamilyId());
            throw new InvalidRefreshTokenException("Session revoked");
        }

        token.setUsedAt(new Date(now));
        repository.save(token);
        String raw2 = newRawToken();
        repository.save(new RefreshToken(hash(raw2), user.getId(), token.getFamilyId(),
                token.getTokenVersion(), token.getSessionStartedAt()));
        return new Rotation(user, raw2);
    }

    /** Ends the session the refresh token belongs to. Unknown tokens are ignored. */
    @Transactional
    public void logout(String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        repository.findByTokenHash(hash(raw)).ifPresent(t -> revokeFamily(t.getFamilyId()));
    }

    @Transactional
    public void revokeAllForUser(String userId) {
        Date now = new Date();
        repository.findByUserId(userId).stream()
                .filter(t -> t.getRevokedAt() == null)
                .forEach(t -> {
                    t.setRevokedAt(now);
                    repository.save(t);
                });
    }

    @Transactional
    public void deleteAllForUser(String userId) {
        repository.deleteByUserId(userId);
    }

    private void revokeFamily(String familyId) {
        Date now = new Date();
        repository.findByFamilyId(familyId).stream()
                .filter(t -> t.getRevokedAt() == null)
                .forEach(t -> {
                    t.setRevokedAt(now);
                    repository.save(t);
                });
    }

    private long sessionMaxMs() {
        return properties.getSessionMaxHours() * 3_600_000L;
    }

    private long sessionIdleMs() {
        return properties.getSessionIdleMinutes() * 60_000L;
    }

    private static String newRawToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
