/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.domain.auth.service;

import com.onibex.builder.auth.domain.auth.config.EmailTemplateProperties;
import com.onibex.builder.auth.domain.auth.dto.EmailDto;
import com.onibex.builder.auth.domain.auth.provider.EmailProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.FileCopyUtils;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Service
public class EmailTemplateService {

    EmailTemplateProperties properties;
    EmailProvider emailProvider;

    private static final Logger log = LoggerFactory.getLogger(EmailTemplateService.class);

    @Autowired
    public EmailTemplateService(EmailTemplateProperties properties, EmailProvider emailProvider) {
        this.properties = properties;
        this.emailProvider = emailProvider;
    }

    public String loadAndProcessTemplate(String templateName, HashMap<String, String> values) throws IOException {
        ClassPathResource resource = new ClassPathResource(templateName);
        String template = FileCopyUtils.copyToString(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8));
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String placeholder = "${" + entry.getKey() + "}";
            template = template.replace(placeholder, entry.getValue());
        }

        return template;
    }

    public String preSignUpBodyBuilder(String code)  {
        HashMap<String, String> values = new HashMap<String, String>();
//            values.put("url", this.properties.getPresignupurl());
            values.put("logo", this.properties.getPresignuplogo());
            values.put("code", code );

        try {
            return loadAndProcessTemplate(this.properties.getPresignuptemplate(),values);
        } catch (IOException e) {
            return null;
        }
    }

    public String createAccountBodyBuilder(String code)  {
        HashMap<String, String> values = new HashMap<String, String>();
        values.put("url", this.properties.getCreateaccounturl());
        values.put("logo", this.properties.getPresignuplogo());
        values.put("code", code );

        try {
            return loadAndProcessTemplate(this.properties.getCreateaccounttemplate(),values);
        } catch (IOException e) {
            return null;
        }
    }

    public String changepasswordBodyBuilder(String code)  {
        HashMap<String, String> values = new HashMap<String, String>();
        values.put("url", this.properties.getChangepasswordurl());
        values.put("logo", this.properties.getPresignuplogo());
        values.put("code", code );

        try {
            return loadAndProcessTemplate(this.properties.getChangepasswordtemplate(),values);
        } catch (IOException e) {
            return null;
        }
    }

    public String nameBuilder(String firstName, String lastName){
        return firstName+" "+lastName;
    }

    public boolean sendEmail(String email, String subject, String htmlbody, String name) {
        log.info("Sending email to: {} with subject: {}", email, subject);
        try {
            Boolean result = this.emailProvider.emailRequest(new EmailDto(email, subject, htmlbody, name));
            log.info("Email provider response for {}: {}", email, result);
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            log.error("Email provider threw exception for {}: {}", email, e.getMessage(), e);
            return false;
        }
    }


}