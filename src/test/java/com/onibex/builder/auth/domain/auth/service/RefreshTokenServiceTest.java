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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RefreshTokenServiceTest {

    private final List<RefreshToken> store = new ArrayList<>();
    private RefreshTokenService service;
    private User user;

    @BeforeEach
    void setUp() {
        RefreshTokenRepository repo = mock(RefreshTokenRepository.class);
        when(repo.save(any())).thenAnswer(i -> {
            RefreshToken t = i.getArgument(0);
            if (!store.contains(t)) store.add(t);
            return t;
        });
        when(repo.findByTokenHash(any())).thenAnswer(i -> store.stream()
                .filter(t -> t.getTokenHash().equals(i.getArgument(0))).findFirst());
        when(repo.findByFamilyId(any())).thenAnswer(i -> store.stream()
                .filter(t -> t.getFamilyId().equals(i.getArgument(0))).toList());
        when(repo.findByUserId(any())).thenAnswer(i -> store.stream()
                .filter(t -> t.getUserId().equals(i.getArgument(0))).toList());

        user = new User("ana@onibex.com", "hash");
        user.setId("u1");
        UserRepository users = mock(UserRepository.class);
        when(users.findById("u1")).thenReturn(Optional.of(user));

        service = new RefreshTokenService(repo, users, new SecurityPolicyProperties());
    }

    @Test
    void rotatesAndOnlyTheNewTokenWorks() {
        String first = service.issue(user);
        RefreshTokenService.Rotation rotation = service.rotate(first);
        assertNotEquals(first, rotation.refreshToken());
        assertSame(user, rotation.user());
        assertDoesNotThrow(() -> service.rotate(rotation.refreshToken()));
    }

    @Test
    void reuseOfARotatedTokenRevokesTheWholeSession() {
        String first = service.issue(user);
        String second = service.rotate(first).refreshToken();
        // Simulate the old token being replayed after the grace window
        RefreshToken old = store.get(0);
        old.setUsedAt(new Date(System.currentTimeMillis() - 60_000));

        assertThrows(InvalidRefreshTokenException.class, () -> service.rotate(first));
        assertThrows(InvalidRefreshTokenException.class, () -> service.rotate(second));
    }

    @Test
    void rejectsIdleAndExpiredSessions() {
        String idle = service.issue(user);
        ReflectionTestUtils.setField(store.get(0), "createdAt", new Date(System.currentTimeMillis() - 31 * 60_000L));
        assertThrows(InvalidRefreshTokenException.class, () -> service.rotate(idle));

        String old = service.issue(user);
        ReflectionTestUtils.setField(store.get(1), "sessionStartedAt", new Date(System.currentTimeMillis() - 9 * 3_600_000L));
        assertThrows(InvalidRefreshTokenException.class, () -> service.rotate(old));
    }

    @Test
    void passwordOrRoleChangeInvalidatesIssuedTokens() {
        String token = service.issue(user);
        user.incrementTokenVersion();
        assertThrows(InvalidRefreshTokenException.class, () -> service.rotate(token));
    }

    @Test
    void logoutEndsTheSession() {
        String token = service.issue(user);
        service.logout(token);
        assertThrows(InvalidRefreshTokenException.class, () -> service.rotate(token));
        assertDoesNotThrow(() -> service.logout("unknown"));
    }
}
