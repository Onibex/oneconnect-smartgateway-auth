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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Password policy (SOC2 MC.98): complexity, reuse history and expiration.
 */
@Service
public class PasswordPolicyService {

    static final int MAX_LENGTH = 64; // bcrypt only uses the first 72 bytes

    private final SecurityPolicyProperties properties;
    private final PasswordEncoder encoder;
    private final PasswordHistoryRepository historyRepository;

    public PasswordPolicyService(SecurityPolicyProperties properties, PasswordEncoder encoder,
                                 PasswordHistoryRepository historyRepository) {
        this.properties = properties;
        this.encoder = encoder;
        this.historyRepository = historyRepository;
    }

    /** Returns one message per broken complexity rule (empty when the password is valid). */
    public List<String> validate(String username, String password) {
        List<String> errors = new ArrayList<>();
        if (password == null) {
            errors.add("Password is required.");
            return errors;
        }
        if (password.length() < properties.getPasswordMinLength()) {
            errors.add("Password must be at least " + properties.getPasswordMinLength() + " characters long.");
        }
        if (password.length() > MAX_LENGTH) {
            errors.add("Password must be at most " + MAX_LENGTH + " characters long.");
        }
        if (password.chars().noneMatch(Character::isUpperCase)) {
            errors.add("Password must contain an uppercase letter.");
        }
        if (password.chars().noneMatch(Character::isLowerCase)) {
            errors.add("Password must contain a lowercase letter.");
        }
        if (password.chars().noneMatch(Character::isDigit)) {
            errors.add("Password must contain a number.");
        }
        if (password.chars().allMatch(Character::isLetterOrDigit)) {
            errors.add("Password must contain a special character.");
        }
        String localPart = username == null ? "" : username.split("@")[0].toLowerCase(Locale.ROOT);
        if (localPart.length() >= 3 && password.toLowerCase(Locale.ROOT).contains(localPart)) {
            errors.add("Password must not contain your username.");
        }
        return errors;
    }

    /**
     * Validates the new password and sets it on the user, keeping the previous hash in the history.
     * The caller saves the user.
     */
    public void applyNewPassword(User user, String newPassword) {
        List<String> errors = validate(user.getUsername(), newPassword);
        if (errors.isEmpty() && isReused(user, newPassword)) {
            errors.add("Password must not be one of your last " + properties.getPasswordHistory() + " passwords.");
        }
        if (!errors.isEmpty()) {
            throw new PasswordPolicyException(errors);
        }

        if (user.getId() != null && user.getPassword() != null) {
            historyRepository.save(new PasswordHistory(user.getId(), user.getPassword()));
            trimHistory(user.getId());
        }
        user.setPassword(encoder.encode(newPassword));
        user.setPasswordChangedAt(new Date());
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
    }

    /** Users without a change date (created before the policy) start counting at their next login. */
    public static boolean isExpired(User user, int expirationDays) {
        Date changedAt = user.getPasswordChangedAt();
        if (changedAt == null || expirationDays <= 0) {
            return false;
        }
        Duration age = Duration.ofMillis(System.currentTimeMillis() - changedAt.getTime());
        return age.toDays() >= expirationDays;
    }

    private boolean isReused(User user, String newPassword) {
        if (user.getPassword() != null && encoder.matches(newPassword, user.getPassword())) {
            return true;
        }
        if (user.getId() == null) {
            return false;
        }
        // The current password counts as one of the last N
        return historyRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .limit(Math.max(0, properties.getPasswordHistory() - 1))
                .anyMatch(h -> encoder.matches(newPassword, h.getPasswordHash()));
    }

    private void trimHistory(String userId) {
        List<PasswordHistory> history = historyRepository.findByUserIdOrderByCreatedAtDesc(userId);
        int keep = Math.max(0, properties.getPasswordHistory() - 1);
        if (history.size() > keep) {
            historyRepository.deleteAll(history.subList(keep, history.size()));
        }
    }
}
