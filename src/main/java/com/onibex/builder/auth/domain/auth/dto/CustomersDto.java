/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.domain.auth.dto;

import com.onibex.builder.auth.app.rest.auth.response.PreSignUpResponse;

import java.util.ArrayList;
import java.util.List;

public class CustomersDto {
    private List<PreSignUpResponse> allCustomers = new ArrayList<>();

    private Integer totalPages;
    private Long totalElements;
    private Integer pageNumber;
    private Integer pageSize;

    public List<PreSignUpResponse> getAllCustomers(){
        return this.allCustomers;
    }
    public void setAllCustomers(List<PreSignUpResponse> allCustomers){
        this.allCustomers = allCustomers;
    }
    public CustomersDto() {
    }

    public Integer getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(Integer totalPages) {
        this.totalPages = totalPages;
    }

    public Long getTotalElements() {
        return totalElements;
    }

    public void setTotalElements(Long totalElements) {
        this.totalElements = totalElements;
    }

    public Integer getPageNumber() {
        return pageNumber;
    }

    public void setPageNumber(Integer pageNumber) {
        this.pageNumber = pageNumber;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }
}
