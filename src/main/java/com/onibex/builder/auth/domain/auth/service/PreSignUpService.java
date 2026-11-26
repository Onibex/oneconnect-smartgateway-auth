/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.domain.auth.service;


import com.onibex.builder.auth.app.rest.auth.request.PostSignUpRequest;
import com.onibex.builder.auth.app.rest.auth.request.PreSignupRequest;
import com.onibex.builder.auth.app.rest.auth.request.SignupRequest;
import com.onibex.builder.auth.app.rest.auth.response.PreSignUpResponse;
import com.onibex.builder.auth.domain.auth.dto.CustomersDto;
import com.onibex.builder.auth.domain.auth.dto.PreSignUpDto;
import com.onibex.builder.auth.domain.auth.entity.PersonalDetails;
import com.onibex.builder.auth.domain.auth.entity.PreSignUp;
import com.onibex.builder.auth.domain.auth.entity.User;
import com.onibex.builder.auth.domain.auth.repository.PreSignUpRepository;
import com.onibex.builder.auth.domain.auth.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


@Service
public class PreSignUpService {

    PreSignUpRepository preSignUpRepository;
    UserService userService;
    PersonalDetailsService personalDetailsService;
    EmailTemplateService emailTemplateService;
    UserRepository userRepository;

    @Value("${customer.status.account}")
    public String customStatus;
    public PreSignUpService(PreSignUpRepository preSignUpRepository,
                            UserService userService,
                            PersonalDetailsService personalDetailsService,
                            UserRepository userRepository,
                            EmailTemplateService emailTemplateService) {
        this.preSignUpRepository = preSignUpRepository;
        this.userService = userService;
        this.personalDetailsService = personalDetailsService;
        this.emailTemplateService=emailTemplateService;
        this.userRepository = userRepository;
    }

    public PreSignUpDto findPreSignUp(String id){
        Optional<PreSignUp> preSignUp = preSignUpRepository.findById(id);
        if(preSignUp.isPresent()){
            return new PreSignUpDto(preSignUp.get().getUsername(),preSignUp.get().getCompanyname(),preSignUp.get().getUsed(), preSignUp.get().getDeploymentType());
        }else{
            return null;
        }
    }

    @Transactional(rollbackFor=Exception.class)
    public void processPreSignUp(PreSignupRequest request) throws Exception {
        if(this.userService.existsByUsername(request.getUsername()) || this.preSignUpRepository.existsByUsername(request.getUsername())){
            throw new Exception("Username already taken");
        }
        PreSignUp signUp = preSignUpRepository.save(new PreSignUp(request));
        String body = this.emailTemplateService.preSignUpBodyBuilder(signUp.getId());
        if(body==null){
            throw new Exception("Email could not be wrote");
        }
        Boolean emailRequest =this.emailTemplateService.sendEmail(signUp.getUsername(),
                    emailTemplateService.properties.getPresignupsubject(),body,emailTemplateService.nameBuilder(signUp.getFirstName(), signUp.getLastName()));
        if (emailRequest==false){
            throw new Exception("Email code could not be send");
        }
    }


    @Transactional
    public void processPostSignUp(PostSignUpRequest request) throws Exception {
        Optional<PreSignUp> signUp = this.preSignUpRepository.findById(request.getId());
        if(!signUp.isPresent()){
            throw new Exception("Token not found or is already used");
        }if(signUp.get().getUsed()){
            throw new Exception("Token is not valid");
        }
        User user = this.userService.registerUser(new SignupRequest(signUp.get().getUsername(), request.getPassword()));
        this.personalDetailsService.savePersonalDetails(new PersonalDetails(signUp.get(), user));
        signUp.get().setUsed(true);
        preSignUpRepository.save(signUp.get());
    }

    public CustomersDto getAllCustomers(String sortOrder, int page, int size) {
        CustomersDto customers = new CustomersDto();
        Sort sort = sortOrder.equalsIgnoreCase("asc") ? Sort.by(Sort.Direction.ASC, "creationDate") : Sort.by(Sort.Direction.DESC, "creationDate");
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<PreSignUp> preSignUpPage = preSignUpRepository.findAll(pageable);
        List<PreSignUpResponse> preSignUpResponses = new ArrayList<>();
        for (PreSignUp preSignUp : preSignUpPage.getContent()) {
            PreSignUpResponse preSignUpResponse = new PreSignUpResponse();
            preSignUpResponse.setId(preSignUp.getId());
            preSignUpResponse.setFirstName(preSignUp.getFirstName());
            preSignUpResponse.setLastName(preSignUp.getLastName());
            preSignUpResponse.setEmail(preSignUp.getUsername());
            preSignUpResponse.setPhone(preSignUp.getPhone());
            preSignUpResponse.setCompanyname(preSignUp.getCompanyname());
            preSignUpResponse.setCountryName(preSignUp.getCountryName());
            preSignUpResponse.setUsed(preSignUp.getUsed());
            preSignUpResponse.setDeploymentType(preSignUp.getDeploymentType());
            preSignUpResponse.setStatusAccount(preSignUp.getStatusAccount());
            preSignUpResponse.setCreationDate(preSignUp.getCreationDate());
            preSignUpResponses.add(preSignUpResponse);
        }

        customers.setAllCustomers(preSignUpResponses);
        customers.setTotalPages(preSignUpPage.getTotalPages());
        customers.setTotalElements(preSignUpPage.getTotalElements());
        customers.setPageNumber(preSignUpPage.getNumber());
        customers.setPageSize(preSignUpPage.getSize());

        return customers;
    }

    public CustomersDto getCustomersBy(String statusAccount, String sortOrder, int page, int size) {
        CustomersDto customers = new CustomersDto();

        Sort sort = sortOrder.equalsIgnoreCase("asc") ? Sort.by(Sort.Direction.ASC, "creationDate") : Sort.by(Sort.Direction.DESC, "creationDate");
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<PreSignUp> preSignUpPage = preSignUpRepository.findAllByStatusAccount(statusAccount, pageable);

        List<PreSignUpResponse> preSignUpResponses = new ArrayList<>();
        for (PreSignUp preSignUp : preSignUpPage.getContent()) {
            PreSignUpResponse preSignUpResponse = new PreSignUpResponse();
            preSignUpResponse.setId(preSignUp.getId());
            preSignUpResponse.setFirstName(preSignUp.getFirstName());
            preSignUpResponse.setLastName(preSignUp.getLastName());
            preSignUpResponse.setEmail(preSignUp.getUsername());
            preSignUpResponse.setPhone(preSignUp.getPhone());
            preSignUpResponse.setCompanyname(preSignUp.getCompanyname());
            preSignUpResponse.setCountryName(preSignUp.getCountryName());
            preSignUpResponse.setUsed(preSignUp.getUsed());
            preSignUpResponse.setDeploymentType(preSignUp.getDeploymentType());
            preSignUpResponse.setStatusAccount(preSignUp.getStatusAccount());
            preSignUpResponse.setCreationDate(preSignUp.getCreationDate());
            preSignUpResponses.add(preSignUpResponse);
        }

        customers.setAllCustomers(preSignUpResponses);
        customers.setTotalPages(preSignUpPage.getTotalPages());
        customers.setTotalElements(preSignUpPage.getTotalElements());
        customers.setPageNumber(preSignUpPage.getNumber());
        customers.setPageSize(preSignUpPage.getSize());

        return customers;
    }
    @Transactional
    public PreSignUp updateCustomer(String id, PreSignUp customers) {

        Optional<PreSignUp> preSignUp = preSignUpRepository.findById(id);
        if (preSignUp.isPresent()) {
            PreSignUp existingCustomer = preSignUp.get();
            existingCustomer.setFirstName(customers.getFirstName());
            existingCustomer.setLastName(customers.getLastName());
            existingCustomer.setUsername(customers.getUsername());
            existingCustomer.setPhone(customers.getPhone());
            existingCustomer.setCompanyname(customers.getCompanyname());
            existingCustomer.setCountryName(customers.getCountryName());
            existingCustomer.setUsed(customers.getUsed());
            existingCustomer.setDeploymentType(customers.getDeploymentType());
            existingCustomer.setStatusAccount(customers.getStatusAccount());

            return preSignUpRepository.save(existingCustomer);
        } else {
            throw new RuntimeException("Customer not found");
        }
    }

    public void createAccount(PreSignUp preSignUp){
        PreSignUp newPreSignUp = new PreSignUp();
        newPreSignUp.setFirstName(preSignUp.getFirstName());
        newPreSignUp.setLastName(preSignUp.getLastName());
        newPreSignUp.setUsername(preSignUp.getUsername());
        newPreSignUp.setCompanyname(preSignUp.getCompanyname());
        newPreSignUp.setUsed(preSignUp.getUsed());
        newPreSignUp.setCountryName(preSignUp.getCountryName());
        newPreSignUp.setStatusAccount(customStatus);
        newPreSignUp.setPhone(preSignUp.getPhone());
        newPreSignUp.setDeploymentType(preSignUp.getDeploymentType());

        preSignUpRepository.save(preSignUp);
    }

    @Transactional
    public void deleteAccountById(String idDetailsUserRole, String username, String idPresignup){

        userService.deleteUserRoleById(idDetailsUserRole);

        personalDetailsService.deletePersonalDetailsById(username);

        userService.deleteUserById(idDetailsUserRole);

        deletePresignup(idPresignup);
    }

    @Transactional
    public void deletePresignup(String idPresignup){
        Optional<PreSignUp> preSignUpOptional = preSignUpRepository.findById(idPresignup);
        if (preSignUpOptional.isPresent()) {
            PreSignUp preSignUp = preSignUpOptional.get();
            preSignUpRepository.delete(preSignUp);
        }
    }



    @Transactional(rollbackFor=Exception.class)
    public void updateStatusAccount(String id, String newStatusAccount) throws Exception {
        Optional<PreSignUp> optionalPreSignUp = preSignUpRepository.findById(id);
        if (optionalPreSignUp.isPresent()) {
            PreSignUp preSignUp = optionalPreSignUp.get();
            preSignUp.setStatusAccount(newStatusAccount);
            preSignUpRepository.save(preSignUp);

            if(newStatusAccount.equals("ACTIVE")){
                String body = this.emailTemplateService.createAccountBodyBuilder(id);
                if(body==null){
                    throw new Exception("Email could not be wrote");
                }
                Boolean emailRequest =this.emailTemplateService.sendEmail(preSignUp.getUsername(),
                        emailTemplateService.properties.getCreateaccountsubject(),body,emailTemplateService.nameBuilder(preSignUp.getFirstName(), preSignUp.getLastName()));
                if (emailRequest==false){
                    throw new Exception("Email code could not be send");
                }
            }
        } else {
            throw new EntityNotFoundException("Can not find PreSignUp with id: " + id);
        }

    }
}
