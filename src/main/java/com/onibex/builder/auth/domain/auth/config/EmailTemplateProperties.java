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

@ConfigurationProperties(prefix = "emailtemplate")
@Configuration("emailtemplate-conf")
public class EmailTemplateProperties {


    private String presignuplogo;
    private String presignupurl;
    private String createaccounturl;
    private String presignuptemplate;
    private String presignupsubject;
    private String createaccountsubject;
    private String createaccounttemplate;
    private String changepasswordurl;
    private String changepasswordsubject;
    private String changepasswordtemplate;

    public String getCreateaccountsubject() {
        return createaccountsubject;
    }

    public void setCreateaccountsubject(String createaccountsubject) {
        this.createaccountsubject = createaccountsubject;
    }

    public String getCreateaccounttemplate() {
        return createaccounttemplate;
    }

    public void setCreateaccounttemplate(String createaccounttemplate) {
        this.createaccounttemplate = createaccounttemplate;
    }

    public String getPresignuplogo() {
        return presignuplogo;
    }

    public void setPresignuplogo(String presignuplogo) {
        this.presignuplogo = presignuplogo;
    }

    public String getCreateaccounturl() {
        return createaccounturl;
    }

    public void setCreateaccounturl(String createaccounturl) {
        this.createaccounturl = createaccounturl;
    }

    public String getPresignuptemplate() {
        return presignuptemplate;
    }

    public void setPresignuptemplate(String presignuptemplate) {
        this.presignuptemplate = presignuptemplate;
    }

    public String getPresignupsubject() {
        return presignupsubject;
    }

    public void setPresignupsubject(String presignupsubject) {
        this.presignupsubject = presignupsubject;
    }

    public String getChangepasswordurl() {
        return changepasswordurl;
    }

    public void setChangepasswordurl(String changepasswordurl) {
        this.changepasswordurl = changepasswordurl;
    }

    public String getChangepasswordsubject() {
        return changepasswordsubject;
    }

    public void setChangepasswordsubject(String changepasswordsubject) {
        this.changepasswordsubject = changepasswordsubject;
    }

    public String getChangepasswordtemplate() {
        return changepasswordtemplate;
    }

    public void setChangepasswordtemplate(String changepasswordtemplate) {
        this.changepasswordtemplate = changepasswordtemplate;
    }
    public String getPresignupurl(){ return this.presignupurl; }
    public void setPresignupurl(String presignupurl){
        this.presignupurl = presignupurl;
    }
}
