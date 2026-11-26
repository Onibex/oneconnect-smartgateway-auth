/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.app.rest.auth.controller;

import com.onibex.builder.auth.app.rest.auth.request.*;
import com.onibex.builder.auth.app.rest.auth.response.JwtResponse;
import com.onibex.builder.auth.app.rest.auth.response.MessageResponse;
import com.onibex.builder.auth.app.rest.auth.response.TokenValidationResponse;
import com.onibex.builder.auth.domain.auth.exception.InvalidRefreshTokenException;
import com.onibex.builder.auth.domain.auth.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.core.AuthenticationException;


import org.springframework.web.bind.annotation.*;

import java.util.Map;


@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    // Same answer for unknown user, wrong password and locked account (no account enumeration)
    private static final String INVALID_CREDENTIALS = "Invalid username or password";

    UserService userService;
    private static final Logger log = LoggerFactory.getLogger(AuthController.class);


    @Autowired
    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/signin")
    public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        log.info("Signin endpoint called for user={}", loginRequest.getUsername());
        try {
            JwtResponse jwt = userService.signin(loginRequest);
            return ResponseEntity.ok(jwt);
        } catch (CredentialsExpiredException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                    "code", "PASSWORD_EXPIRED",
                    "message", "Your password has expired. Use 'Forgot password' to set a new one."));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new MessageResponse(INVALID_CREDENTIALS));
        }
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        try {
            return ResponseEntity.ok(userService.refresh(request.getRefreshToken()));
        } catch (InvalidRefreshTokenException e) {
            log.info("Refresh rejected: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new MessageResponse("Session expired"));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestBody(required = false) RefreshTokenRequest request) {
        userService.logout(request == null ? null : request.getRefreshToken());
        return ResponseEntity.ok(new MessageResponse("Logged out"));
    }

    @PostMapping("/validatetoken")
    public ResponseEntity<?> validateToken(@RequestBody TokenValidationRequest token) {
        TokenValidationResponse jwtValidation = userService.validateAccessToken(token.getToken());
        if(jwtValidation!=null){
            return ResponseEntity.ok(jwtValidation);
        }else {
            return new ResponseEntity<String>("Unauthorized", HttpStatus.UNAUTHORIZED);
        }
    }


    /**
    @PostMapping("/signup")
    public ResponseEntity<?> registerUser(@Valid @RequestBody SignupRequest signUpRequest) {
        if (userService.existsByUsername(signUpRequest.getUsername())) {
            return ResponseEntity
                    .badRequest()
                    .body(new MessageResponse("Error: Username is already taken!"));
        }
        userService.registerUser(signUpRequest);
        return ResponseEntity.ok(new MessageResponse("User registered successfully!"));
    }
    */



}
