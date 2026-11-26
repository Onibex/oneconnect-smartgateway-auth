/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.domain.auth.service;

import com.onibex.builder.auth.app.rest.auth.request.ChangePasswordRequest;
import com.onibex.builder.auth.app.rest.auth.request.ProcessChangePasswordRequest;
import com.onibex.builder.auth.domain.auth.config.ChangePasswordTokenProperties;
import com.onibex.builder.auth.domain.auth.dto.PersonalDetailsDto;
import com.onibex.builder.auth.domain.auth.entity.ChangePasswordToken;
import com.onibex.builder.auth.domain.auth.entity.PersonalDetails;
import com.onibex.builder.auth.domain.auth.entity.User;
import com.onibex.builder.auth.domain.auth.repository.ChangePasswordTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Optional;

@Service
public class ChangePasswordService {

    private final ChangePasswordTokenRepository repository;
    private final UserService userService;
    private final EmailTemplateService emailTemplateService;
    private final ChangePasswordTokenProperties properties;
    private final PersonalDetailsService personalDetailsService;

    private static final Logger log = LoggerFactory.getLogger(ChangePasswordService.class);


    @Autowired
    public ChangePasswordService(ChangePasswordTokenRepository repository, UserService userService,
                                 EmailTemplateService emailTemplateService,ChangePasswordTokenProperties properties,PersonalDetailsService personalDetailsService) {
        this.repository = repository;
        this.userService = userService;
        this.emailTemplateService = emailTemplateService;
        this.properties = properties;
        this.personalDetailsService = personalDetailsService;
    }
    public Boolean createPasswordChangeRequest(ChangePasswordRequest changePasswordRequest) {
        log.info("Change password request for: {}", changePasswordRequest.getUsername());

        if (!userService.existsByUsername(changePasswordRequest.getUsername())) {
            log.warn("Username does not exist: {}", changePasswordRequest.getUsername());
            return false;
        }

        PersonalDetailsDto userDetails = personalDetailsService.findByUsername(changePasswordRequest.getUsername());
        if (userDetails == null) {
            log.error("PersonalDetails not found for: {}", changePasswordRequest.getUsername());
            return false;
        }

        // The token id is the secret of the reset link: never log it
        ChangePasswordToken token = repository.save(new ChangePasswordToken(changePasswordRequest.getUsername()));
        log.info("Password reset link created for: {}", changePasswordRequest.getUsername());

        String body = emailTemplateService.changepasswordBodyBuilder(token.getId());
        if (body == null) {
            log.error("Email body build failed for password reset of: {}", changePasswordRequest.getUsername());
            return false;
        }

        Boolean result =this.emailTemplateService.sendEmail(changePasswordRequest.getUsername(),
                emailTemplateService.properties.getChangepasswordsubject(),emailTemplateService.changepasswordBodyBuilder(token.getId()),emailTemplateService.nameBuilder(userDetails.getFirstName(), userDetails.getLastName()));
        log.info("Email send result: {}", result);
        return Boolean.TRUE.equals(result);
    }

    /** Throws PasswordPolicyException when the new password breaks the policy (the link stays usable). */
    @Transactional
    public Boolean processPasswordChange(ProcessChangePasswordRequest request) {
        Optional<ChangePasswordToken> token = repository.findById(request.getId());
        if (!token.isPresent()) {
            log.warn("Password reset rejected: unknown link");
            return false;
        }

        if (isTokenAlive(token.get().getCreationDate()) && !token.get().getUsed()) {
            this.userService.changePassword(token.get().getUsername(), request.getPassword());
            // Single use: the same link cannot change the password again
            token.get().setUsed(true);
            repository.save(token.get());
            log.info("Password changed via reset link for: {}", token.get().getUsername());
            return true;
        }

        log.warn("Password reset rejected: link expired or already used for: {}", token.get().getUsername());
        return false;
    }

    private Boolean isTokenAlive(Date creationDate) {
        long lifeToken = properties.getCaducityms();
        long currentTime = System.currentTimeMillis();
        long tokenExpirationTime = creationDate.getTime() + lifeToken;
        return currentTime <= tokenExpirationTime;
    }



}
