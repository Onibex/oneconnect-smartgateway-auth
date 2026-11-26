/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.app.rest.auth.controller;

import com.onibex.builder.auth.app.rest.auth.request.ChangePasswordRequest;
import com.onibex.builder.auth.app.rest.auth.request.PostSignUpRequest;
import com.onibex.builder.auth.app.rest.auth.request.ProcessChangePasswordRequest;
import com.onibex.builder.auth.domain.auth.exception.PasswordPolicyException;
import com.onibex.builder.auth.domain.auth.service.ChangePasswordService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/changepassword")
public class ChangePasswordController {

    private final ChangePasswordService service;

    @Autowired
    public ChangePasswordController(ChangePasswordService service) {
        this.service = service;
    }

    @PostMapping("/request")
    public ResponseEntity<?> postSignUp(@Valid @RequestBody ChangePasswordRequest changePasswordRequest) {
            if(this.service.createPasswordChangeRequest(changePasswordRequest)){
                return ResponseEntity.ok("the link to change the password has been sent");
            }else{
                return ResponseEntity
                        .badRequest()
                        .body("Failure to process request");
            }
    }

    @PostMapping("/process")
    public ResponseEntity<?> postSignUp(@Valid @RequestBody ProcessChangePasswordRequest processChangePasswordRequest) {
        try {
            if(this.service.processPasswordChange(processChangePasswordRequest)){
                return ResponseEntity.ok("Password has been changed");
            }else{
                return ResponseEntity
                        .badRequest()
                        .body("Token not valid");
            }
        } catch (PasswordPolicyException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage(), "errors", e.getErrors()));
        }
    }
}
