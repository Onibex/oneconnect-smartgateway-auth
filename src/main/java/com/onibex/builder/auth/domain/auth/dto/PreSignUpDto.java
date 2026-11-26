/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.domain.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class PreSignUpDto {

    private String username;
    private String companyname;
    private Boolean isUsed;

    /**
     * Possible values:
     * onibex_onprem
     * client_onprem
     * confluent_cloud
     * */
    private String deploymentType;

    public PreSignUpDto(String username, String companyname,Boolean isUsed) {
        this.username = username;
        this.companyname = companyname;
        this.isUsed = isUsed;
    }

    public PreSignUpDto(String username, String companyname,Boolean isUsed, String deploymentType) {
        this.username = username;
        this.companyname = companyname;
        this.isUsed = isUsed;
        this.deploymentType = deploymentType;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getCompanyname() {
        return companyname;
    }

    public void setCompanyname(String companyname) {
        this.companyname = companyname;
    }

    public Boolean getUsed() {
        return isUsed;
    }

    public void setUsed(Boolean used) {
        isUsed = used;
    }

    public String getDeploymentType() {
        return deploymentType;
    }

    public void setDeploymentType(String deploymentType) {
        this.deploymentType = deploymentType;
    }
}
