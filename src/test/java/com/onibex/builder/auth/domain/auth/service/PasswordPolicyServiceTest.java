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
import com.onibex.builder.auth.domain.auth.entity.PasswordHistory;
import com.onibex.builder.auth.domain.auth.entity.User;
import com.onibex.builder.auth.domain.auth.exception.PasswordPolicyException;
import com.onibex.builder.auth.domain.auth.repository.PasswordHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PasswordPolicyServiceTest {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private PasswordHistoryRepository historyRepository;
    private PasswordPolicyService service;
    private final List<PasswordHistory> history = new ArrayList<>();

    @BeforeEach
    void setUp() {
        historyRepository = mock(PasswordHistoryRepository.class);
        when(historyRepository.findByUserIdOrderByCreatedAtDesc("u1")).thenAnswer(i -> List.copyOf(history));
        when(historyRepository.save(any())).thenAnswer(i -> {
            history.add(0, i.getArgument(0));
            return i.getArgument(0);
        });
        service = new PasswordPolicyService(new SecurityPolicyProperties(), encoder, historyRepository);
    }

    @Test
    void acceptsCompliantPassword() {
        assertTrue(service.validate("ana.perez@onibex.com", "Tr0ub4dor&3xyz").isEmpty());
    }

    @Test
    void rejectsEachBrokenRule() {
        assertFalse(service.validate("a@x.com", "Short1!").isEmpty());
        assertTrue(service.validate("a@x.com", "alllowercase123!").contains("Password must contain an uppercase letter."));
        assertTrue(service.validate("a@x.com", "ALLUPPERCASE123!").contains("Password must contain a lowercase letter."));
        assertTrue(service.validate("a@x.com", "NoDigitsHere!!!").contains("Password must contain a number."));
        assertTrue(service.validate("a@x.com", "NoSpecialChar123").contains("Password must contain a special character."));
        assertTrue(service.validate("ana.perez@onibex.com", "Ana.Perez2026!x").contains("Password must not contain your username."));
    }

    @Test
    void rejectsCurrentAndRecentPasswordsButAllowsOlderOnes() {
        User user = new User("ana@onibex.com", encoder.encode("Initial#Pass01"));
        user.setId("u1");
        String[] passwords = {"Second#Pass002", "Third#Pass0003", "Fourth#Pass004", "Fifth#Pass0005", "Sixth#Pass0006"};
        for (String p : passwords) {
            service.applyNewPassword(user, p);
        }
        // Current + the last 4 in history are blocked (last 5 passwords)
        PasswordPolicyException ex = assertThrows(PasswordPolicyException.class,
                () -> service.applyNewPassword(user, "Sixth#Pass0006"));
        assertTrue(ex.getMessage().contains("last 5"));
        assertThrows(PasswordPolicyException.class, () -> service.applyNewPassword(user, "Second#Pass002"));
        // Initial#Pass01 was 6 passwords ago
        assertDoesNotThrow(() -> service.applyNewPassword(user, "Initial#Pass01"));
        assertNotNull(user.getPasswordChangedAt());
        verify(historyRepository, atLeastOnce()).deleteAll(any());
    }

    @Test
    void expirationCountsFromLastChangeAndSkipsLegacyUsers() {
        User user = new User("ana@onibex.com", "x");
        assertFalse(PasswordPolicyService.isExpired(user, 90));
        user.setPasswordChangedAt(new Date(System.currentTimeMillis() - 91L * 86_400_000L));
        assertTrue(PasswordPolicyService.isExpired(user, 90));
        user.setPasswordChangedAt(new Date(System.currentTimeMillis() - 10L * 86_400_000L));
        assertFalse(PasswordPolicyService.isExpired(user, 90));
    }
}
