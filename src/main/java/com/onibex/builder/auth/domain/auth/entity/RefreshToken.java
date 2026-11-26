/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.domain.auth.entity;

import jakarta.persistence.*;

import java.util.Date;

/**
 * Opaque refresh token. Only the SHA-256 hash of the token is stored.
 * All tokens issued from the same login share a familyId; a rotated token that is presented again
 * (reuse) revokes the whole family.
 */
@Entity
@Table(name = "refresh_token", indexes = {
        @Index(name = "idx_refresh_token_family", columnList = "familyId"),
        @Index(name = "idx_refresh_token_user", columnList = "userId")
})
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String familyId;

    /** User token version at issue time; a later password/role change invalidates the token. */
    @Column(nullable = false)
    private Integer tokenVersion;

    /** Start of the login session (absolute session limit). */
    @Column(nullable = false)
    private Date sessionStartedAt;

    @Column(nullable = false)
    private Date createdAt;

    private Date usedAt;

    private Date revokedAt;

    public RefreshToken() {
    }

    public RefreshToken(String tokenHash, String userId, String familyId, Integer tokenVersion, Date sessionStartedAt) {
        this.tokenHash = tokenHash;
        this.userId = userId;
        this.familyId = familyId;
        this.tokenVersion = tokenVersion;
        this.sessionStartedAt = sessionStartedAt;
        this.createdAt = new Date();
    }

    public String getId() {
        return id;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public String getUserId() {
        return userId;
    }

    public String getFamilyId() {
        return familyId;
    }

    public Integer getTokenVersion() {
        return tokenVersion;
    }

    public Date getSessionStartedAt() {
        return sessionStartedAt;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public Date getUsedAt() {
        return usedAt;
    }

    public void setUsedAt(Date usedAt) {
        this.usedAt = usedAt;
    }

    public Date getRevokedAt() {
        return revokedAt;
    }

    public void setRevokedAt(Date revokedAt) {
        this.revokedAt = revokedAt;
    }
}
