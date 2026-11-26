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
import com.onibex.builder.auth.app.rest.auth.request.SignupRequest;
import com.onibex.builder.auth.app.rest.auth.response.JwtResponse;
import com.onibex.builder.auth.app.rest.auth.response.TokenValidationResponse;
import com.onibex.builder.auth.domain.auth.config.SecurityPolicyProperties;
import com.onibex.builder.auth.domain.auth.entity.Role;
import com.onibex.builder.auth.domain.auth.entity.User;
import com.onibex.builder.auth.domain.auth.enums.ERole;
import com.onibex.builder.auth.domain.auth.exception.PasswordPolicyException;
import com.onibex.builder.auth.domain.auth.jwt.JwtUtils;
import com.onibex.builder.auth.domain.auth.repository.PasswordHistoryRepository;
import com.onibex.builder.auth.domain.auth.repository.RoleRepository;
import com.onibex.builder.auth.domain.auth.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserService {

    AuthenticationManager authenticationManager;

    UserRepository userRepository;

    RoleRepository roleRepository;

    PasswordEncoder encoder;

    JwtUtils jwtUtils;

    PasswordPolicyService passwordPolicyService;

    RefreshTokenService refreshTokenService;

    PasswordHistoryRepository passwordHistoryRepository;

    SecurityPolicyProperties securityPolicyProperties;

    private static final Logger log = LoggerFactory.getLogger(UserService.class);


    public UserService(AuthenticationManager authenticationManager, UserRepository userRepository, RoleRepository roleRepository,
                       PasswordEncoder encoder, JwtUtils jwtUtils, PasswordPolicyService passwordPolicyService,
                       RefreshTokenService refreshTokenService, PasswordHistoryRepository passwordHistoryRepository,
                       SecurityPolicyProperties securityPolicyProperties) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.encoder = encoder;
        this.jwtUtils = jwtUtils;
        this.passwordPolicyService = passwordPolicyService;
        this.refreshTokenService = refreshTokenService;
        this.passwordHistoryRepository = passwordHistoryRepository;
        this.securityPolicyProperties = securityPolicyProperties;
    }

    public User registerUser(SignupRequest signUpRequest){
        List<String> errors = passwordPolicyService.validate(signUpRequest.getUsername(), signUpRequest.getPassword());
        if (!errors.isEmpty()) {
            throw new PasswordPolicyException(errors);
        }
        User user = new User(signUpRequest.getUsername(),
                encoder.encode(signUpRequest.getPassword()));
        user.setPasswordChangedAt(new Date());
        Set<Role> roles = new HashSet<>();
        Role userRole = roleRepository.findByName(ERole.ROLE_USER)
                .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
        roles.add(userRole);
        user.setRoles(roles);
        return userRepository.save(user);
    }

    public Boolean existsByUsername(String username){
        return userRepository.existsByUsername(username);
    }

    public Optional<User> findByUsername(String username){
        return this.userRepository.findByUsername(username);
    }

    /**
     * Throws BadCredentialsException (wrong user/password), LockedException (too many failed attempts)
     * or CredentialsExpiredException (password older than the expiration policy).
     */
    public JwtResponse signin(LoginRequest loginRequest){
        log.info("Login attempt user={}", loginRequest.getUsername());

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getUsername(),
                            loginRequest.getPassword()));
        } catch (LockedException ex) {
            log.warn("Login rejected, account locked user={}", loginRequest.getUsername());
            throw ex;
        } catch (CredentialsExpiredException ex) {
            log.warn("Login rejected, password expired user={}", loginRequest.getUsername());
            throw ex;
        } catch (BadCredentialsException ex) {
            log.warn("Login failed user={}", loginRequest.getUsername());
            registerFailedAttempt(loginRequest.getUsername());
            throw ex;
        }

        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new BadCredentialsException("Bad credentials"));
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        if (user.getPasswordChangedAt() == null) {
            // Accounts created before the policy: expiration counts from their first login after deploy
            user.setPasswordChangedAt(new Date());
        }
        userRepository.save(user);

        log.info("Login success user={}", userDetails.getUsername());
        return buildTokens(user, refreshTokenService.issue(user));
    }

    /** Exchanges a refresh token for a new access token and a new (rotated) refresh token. */
    public JwtResponse refresh(String refreshToken) {
        RefreshTokenService.Rotation rotation = refreshTokenService.rotate(refreshToken);
        return buildTokens(rotation.user(), rotation.refreshToken());
    }

    public void logout(String refreshToken) {
        refreshTokenService.logout(refreshToken);
    }

    /** Valid signature, not expired and not revoked (token version still current). */
    public TokenValidationResponse validateAccessToken(String token) {
        TokenValidationResponse response = jwtUtils.checkToken(token);
        if (response == null) {
            return null;
        }
        Optional<User> user = userRepository.findByUsername(response.getUsername());
        if (user.isEmpty() || user.get().getTokenVersion() != jwtUtils.getTokenVersion(token)) {
            log.warn("Revoked access token presented user={}", response.getUsername());
            return null;
        }
        return response;
    }

    /** Throws PasswordPolicyException when the new password breaks the policy. */
    @Transactional
    public boolean changePassword(String username, String password){
        log.info("Password change requested for user={}", username);

        Optional<User> user = userRepository.findByUsername(username);
        if(user.isPresent()==false){
            log.warn("Password change failed user not found={}", username);
            return false;
        }else {
            passwordPolicyService.applyNewPassword(user.get(), password);
            revokeSessions(user.get());
            log.info("Password changed for user={}", username);
            return true;
        }
    }

    @Transactional
    public void deleteUserRoleById(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        user.getRoles().clear();
        revokeSessions(user);
    }

    @Transactional
    public void deleteUserById(String idUser){
        Optional<User> userOptional = userRepository.findById(idUser);
        if(userOptional.isPresent()){
            User user = userOptional.get();
            refreshTokenService.deleteAllForUser(user.getId());
            passwordHistoryRepository.deleteByUserId(user.getId());
            userRepository.delete(user);
        }
    }

    @Transactional
    public String updateUserRoleByUsername(String username, String roleName) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        Role role = roleRepository.findByName(ERole.valueOf(roleName))
                .orElseThrow(() -> new EntityNotFoundException("Role not found"));
        user.getRoles().clear();
        user.getRoles().add(role);
        revokeSessions(user);
        log.info("Role changed user={} role={}", username, roleName);
        return "User role has been updated succesfully";
    }


    public ERole getUserRoleByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado"));
        return user.getRoles()
                .stream()
                .findFirst()
                .map(Role::getName)
                .orElse(ERole.ROLE_USER); // Rol por defecto si no se encuentran roles
    }

    private void registerFailedAttempt(String username) {
        userRepository.findByUsername(username).ifPresent(user -> {
            int attempts = user.getFailedAttempts() + 1;
            if (attempts >= securityPolicyProperties.getMaxFailedAttempts()) {
                user.setLockedUntil(new Date(System.currentTimeMillis()
                        + securityPolicyProperties.getLockoutMinutes() * 60_000L));
                user.setFailedAttempts(0);
                log.warn("Account locked for {} minutes after {} failed attempts user={}",
                        securityPolicyProperties.getLockoutMinutes(), attempts, username);
            } else {
                user.setFailedAttempts(attempts);
            }
            userRepository.save(user);
        });
    }

    /** Invalidates every access and refresh token already issued to the user. */
    private void revokeSessions(User user) {
        user.incrementTokenVersion();
        userRepository.save(user);
        refreshTokenService.revokeAllForUser(user.getId());
    }

    private JwtResponse buildTokens(User user, String refreshToken) {
        List<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toList());
        String accessToken = jwtUtils.generateAccessToken(user.getUsername(), roles, user.getTokenVersion());
        return new JwtResponse(accessToken, user.getUsername(), roles, refreshToken, jwtUtils.getExpirationSeconds());
    }
}
