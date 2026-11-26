/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.domain.auth.service;

import com.onibex.builder.auth.app.rest.auth.request.LoginRequest;
import com.onibex.builder.auth.domain.auth.config.SecurityPolicyProperties;
import com.onibex.builder.auth.domain.auth.entity.User;
import com.onibex.builder.auth.domain.auth.jwt.JwtConfig;
import com.onibex.builder.auth.domain.auth.jwt.JwtUtils;
import com.onibex.builder.auth.domain.auth.repository.PasswordHistoryRepository;
import com.onibex.builder.auth.domain.auth.repository.RoleRepository;
import com.onibex.builder.auth.domain.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UserServiceLockoutTest {

    private User user;
    private UserService service;
    private JwtUtils jwtUtils;
    private UserRepository users;

    @BeforeEach
    void setUp() {
        user = new User("ana@onibex.com", "hash");
        user.setId("u1");
        users = mock(UserRepository.class);
        when(users.findByUsername("ana@onibex.com")).thenReturn(Optional.of(user));

        AuthenticationManager authManager = mock(AuthenticationManager.class);
        when(authManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        JwtConfig jwtConfig = new JwtConfig();
        jwtConfig.setSecret("FEAEE6FE770F2DB438BD6BBA3AE4989CC0D23A9C57DE77BE6B1D683AC703A47FAAAA");
        jwtConfig.setExpirationms(900_000);
        jwtUtils = new JwtUtils(jwtConfig);

        SecurityPolicyProperties props = new SecurityPolicyProperties();
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
        service = new UserService(authManager, users, mock(RoleRepository.class), encoder, jwtUtils,
                new PasswordPolicyService(props, encoder, mock(PasswordHistoryRepository.class)),
                mock(RefreshTokenService.class), mock(PasswordHistoryRepository.class), props);
    }

    @Test
    void locksAccountAfterTenFailedAttempts() {
        LoginRequest request = new LoginRequest();
        request.setUsername("ana@onibex.com");
        request.setPassword("wrong-password");
        for (int i = 0; i < 9; i++) {
            assertThrows(BadCredentialsException.class, () -> service.signin(request));
            assertNull(user.getLockedUntil());
        }
        assertThrows(BadCredentialsException.class, () -> service.signin(request));
        assertNotNull(user.getLockedUntil());
        long minutes = (user.getLockedUntil().getTime() - System.currentTimeMillis()) / 60_000;
        assertTrue(minutes >= 14 && minutes <= 15);
        assertEquals(0, user.getFailedAttempts());
    }

    @Test
    void lockedFlagFollowsLockedUntil() {
        user.setLockedUntil(new Date(System.currentTimeMillis() + 60_000));
        assertFalse(UserDetailsImpl.build(user).isAccountNonLocked());
        user.setLockedUntil(new Date(System.currentTimeMillis() - 1));
        assertTrue(UserDetailsImpl.build(user).isAccountNonLocked());
    }

    @Test
    void accessTokenIsRejectedAfterTokenVersionChanges() {
        String token = jwtUtils.generateAccessToken("ana@onibex.com", List.of("ROLE_USER"), user.getTokenVersion());
        assertNotNull(service.validateAccessToken(token));
        user.incrementTokenVersion(); // password or role change
        assertNull(service.validateAccessToken(token));
        assertNull(service.validateAccessToken("not-a-jwt"));
    }
}
