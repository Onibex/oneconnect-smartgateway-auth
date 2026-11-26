/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.app.rest.auth.controller;

import com.onibex.builder.auth.app.rest.auth.response.MessageResponse;
import com.onibex.builder.auth.app.rest.auth.response.TokenValidationResponse;
import com.onibex.builder.auth.domain.auth.dto.PersonalDetailsDto;
import com.onibex.builder.auth.domain.auth.dto.PreSignUpDto;
import com.onibex.builder.auth.domain.auth.jwt.JwtUtils;
import com.onibex.builder.auth.domain.auth.service.PersonalDetailsService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/personaldetails")
public class PersonalDetailsController {

    private final PersonalDetailsService personalDetailsService;
    private final JwtUtils jwtUtils;

    @Autowired
    public PersonalDetailsController(PersonalDetailsService personalDetailsService,JwtUtils jwtUtils) {
        this.personalDetailsService = personalDetailsService;
        this.jwtUtils=jwtUtils;
    }

    @GetMapping()
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<?> getpreSignUp(HttpServletRequest request) {
        TokenValidationResponse tokenValidationResponse = jwtUtils.checkToken(jwtUtils.parseJwt(request));
        if (tokenValidationResponse!=null){
            PersonalDetailsDto personalDetailsDto = personalDetailsService.findByUsername(tokenValidationResponse.getUsername());
            if(personalDetailsDto!=null){
                return ResponseEntity.ok(personalDetailsDto);
            }else {
                return ResponseEntity.badRequest().body(new MessageResponse("Error: information not found"));
            }

        }else{
            return ResponseEntity.badRequest().body(new MessageResponse("Error: token not valid"));
        }
    }

    @GetMapping("/{username}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getPersonalDetailsByUsername(@PathVariable String username) {

            PersonalDetailsDto personalDetailsDto = personalDetailsService.findByUsername(username);
            if(personalDetailsDto!=null){
                return ResponseEntity.ok(personalDetailsDto);
            }else {
                return ResponseEntity.badRequest().body(new MessageResponse("Error: information not found"));
            }

    }

}
