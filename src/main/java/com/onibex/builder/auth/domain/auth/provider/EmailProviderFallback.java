/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.domain.auth.provider;

import com.onibex.builder.auth.domain.auth.dto.EmailDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class EmailProviderFallback implements EmailProvider {

    private static final Logger log = LoggerFactory.getLogger(EmailProviderFallback.class);

    @Override
    public Boolean emailRequest(EmailDto emailDto) {
        log.error("Email service unreachable - failed to send email to: {}", emailDto.getEmail());
        return false;
    }
}