/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.domain.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@ConfigurationProperties(prefix = "changepasswordtoken")
@Configuration("changepasswordtoken-conf")
public class ChangePasswordTokenProperties {


    private Long caducityms;

    public Long getCaducityms() {
        return caducityms;
    }

    public void setCaducityms(Long caducityms) {
        this.caducityms = caducityms;
    }
}
