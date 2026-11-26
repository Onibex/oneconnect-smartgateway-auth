/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.domain.auth.service;

import com.onibex.builder.auth.domain.auth.dto.PersonalDetailsDto;
import com.onibex.builder.auth.domain.auth.entity.PersonalDetails;
import com.onibex.builder.auth.domain.auth.entity.User;
import com.onibex.builder.auth.domain.auth.repository.PersonalDetailsRepository;
import com.onibex.builder.auth.domain.auth.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class PersonalDetailsService {

    private final PersonalDetailsRepository personalDetailsRepository;
    private final UserService userService;
    private UserRepository userRepository;

    @Autowired
    public PersonalDetailsService(PersonalDetailsRepository personalDetailsRepository,UserService userService, UserRepository userRepository) {
        this.personalDetailsRepository = personalDetailsRepository;
        this.userService=userService;
        this.userRepository = userRepository;
    }

    public void savePersonalDetails(PersonalDetails personalDetails){
        personalDetailsRepository.save(personalDetails);
    }

    public PersonalDetailsDto findByUsername(String username){
        Optional<User> user = userService.findByUsername(username);
        if(user.isPresent()){
            PersonalDetails personalDetails = this.personalDetailsRepository.findByUser(user.get());
            if(personalDetails!=null){
                return new PersonalDetailsDto(personalDetails);
            }
        }
        return null;
    }

    @Transactional
    public void deletePersonalDetailsById(String username){

        Optional<User> user = userService.findByUsername(username);
        if(user.isPresent()){
            PersonalDetails personalDetailsFind = this.personalDetailsRepository.findByUser(user.get());
            if(personalDetailsFind!=null){
                PersonalDetails personalDetails = personalDetailsFind;
                personalDetailsRepository.delete(personalDetails);
            }
        }
    }

}
