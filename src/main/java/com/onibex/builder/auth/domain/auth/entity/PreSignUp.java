/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.domain.auth.entity;

import com.onibex.builder.auth.app.rest.auth.request.PreSignupRequest;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Date;

@Entity
public class PreSignUp {

    @NotBlank
    @GeneratedValue(strategy = GenerationType.UUID)
    @Id
    private String id;

    @NotBlank
    @Size(max = 50)
    @Email
    @Column(unique=true)
    private String username;

    @NotBlank
    @Size(max = 50)
    private String companyname;

    @NotBlank
    @Size(max = 50)
    private String firstName;

    @NotBlank
    @Size(max = 50)
    private String lastName;

    @Size(max = 25)
    private String phone;

    @NotNull
    private Boolean isUsed;

    @NotNull
    private Date creationDate;

    @Size(max = 100)
    private String deploymentType;

    @Size(max = 100)
    private String countryName;

    @Size(max = 100)
    private String statusAccount;

    public PreSignUp() {

    }

    public PreSignUp(PreSignupRequest request) {
        this.username = request.getUsername();
        this.companyname = request.getCompanyname();
        this.creationDate = new Date();
        this.firstName = request.getFirstName();
        this.lastName = request.getLastName();
        this.phone = request.getPhone();
        this.deploymentType = request.getDeploymentType();
        this.isUsed = false;
        this.creationDate = new Date();
        this.countryName = request.getCountryName();
        this.statusAccount = request.getStatusAccount();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Date getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(Date creationDate) {
        this.creationDate = creationDate;
    }

    public String getDeploymentType() {
        return deploymentType;
    }

    public void setDeploymentType(String deploymentType) {
        this.deploymentType = deploymentType;
    }
    public String getCountryName(){ return this.countryName;}
    public void setCountryName(String countryName){ this.countryName = countryName; }
    public String getStatusAccount(){ return this.statusAccount; }
    public void setStatusAccount(String statusAccount){ this.statusAccount = statusAccount; }

}
