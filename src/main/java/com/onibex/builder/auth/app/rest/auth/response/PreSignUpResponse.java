/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.app.rest.auth.response;

import java.util.Date;

public class PreSignUpResponse {
    private String id;
    private String firstName;

    private String lastName;
    private String email;

    private String phone;

    private String companyname;
    private String countryName;
    private Boolean isUsed;
    private String deploymentType;
    private String statusAccount;
    private Date creationDate;

    public PreSignUpResponse() {
    }

    public String getId(){ return this.id;}
    public void setId(String id){ this.id = id; }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getCompanyname() {
        return companyname;
    }

    public void setCompanyname(String companyname) {
        this.companyname = companyname;
    }

    public String getCountryName() {
        return countryName;
    }

    public void setCountryName(String countryName) {
        this.countryName = countryName;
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
    public String getStatusAccount(){ return this.statusAccount;}
    public void setStatusAccount(String statusAccount){ this.statusAccount = statusAccount; }
    public Date getCreationDate(){ return this.creationDate; }
    public void setCreationDate(Date creationDate){ this.creationDate = creationDate; }

}
