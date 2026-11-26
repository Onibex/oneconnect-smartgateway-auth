/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - Auth.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.builder.auth.app.rest.auth.controller;

import com.onibex.builder.auth.app.rest.auth.request.PostSignUpRequest;
import com.onibex.builder.auth.app.rest.auth.request.PreSignupRequest;
import com.onibex.builder.auth.app.rest.auth.response.MessageResponse;
import com.onibex.builder.auth.domain.auth.dto.CustomersDto;
import com.onibex.builder.auth.domain.auth.dto.PreSignUpDto;
import com.onibex.builder.auth.domain.auth.entity.PreSignUp;
import com.onibex.builder.auth.domain.auth.entity.User;
import com.onibex.builder.auth.domain.auth.enums.ERole;
import com.onibex.builder.auth.domain.auth.jwt.JwtUtils;
import com.onibex.builder.auth.domain.auth.service.PersonalDetailsService;
import com.onibex.builder.auth.domain.auth.service.PreSignUpService;
import com.onibex.builder.auth.domain.auth.service.UserService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/v1/presignup")
public class PreSignUpController {

    PreSignUpService preSignUpService;
    JwtUtils jwtUtils;
    PersonalDetailsService personalDetailsService;
    UserService userService;

    @Autowired
    public PreSignUpController(PreSignUpService preSignUpService,
                               PersonalDetailsService personalDetailsService,
                               UserService userService) {
        this.preSignUpService = preSignUpService;
        this.personalDetailsService = personalDetailsService;
        this.userService = userService;
    }


    @PostMapping()
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> preSignUp(@Valid @RequestBody PreSignupRequest preSignupRequest) {
        try{
        this.preSignUpService.processPreSignUp(preSignupRequest);
            return ResponseEntity.ok(true);
        }catch (Exception e){
            return ResponseEntity
                    .badRequest()
                    .body(new MessageResponse(e.getMessage()));
        }
    }

     @PostMapping("/postsignup")
     public ResponseEntity<?> postSignUp(@Valid @RequestBody PostSignUpRequest pretSignUpRequest) {
        try{
            this.preSignUpService.processPostSignUp(pretSignUpRequest);
            return ResponseEntity.ok("User created");
        }catch (Exception e){
            return ResponseEntity
                    .badRequest()
                    .body(e.getMessage());
        }
     }

    @GetMapping("/{id}")
    public ResponseEntity<?> getpreSignUp(@PathVariable String id) {
        PreSignUpDto preSignUpDto = preSignUpService.findPreSignUp(id);
        if (preSignUpDto==null) {
            return ResponseEntity
                    .badRequest()
                    .body(new MessageResponse("Error: request not found"));
        }else if(preSignUpDto.getUsed()==true){
            return ResponseEntity
                    .badRequest()
                    .body(new MessageResponse("Error: request not valid"));
        }
        return ResponseEntity.ok(preSignUpDto);
    }

    @GetMapping("/customers")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CustomersDto> getAllCustomers(
            @RequestParam(required = false) String sortOrder,
            @RequestParam(required = false) int page,
            @RequestParam(required = false) int size) {

        CustomersDto customers = preSignUpService.getAllCustomers(sortOrder, page, size);
        return ResponseEntity.ok(customers);
    }
    @GetMapping("/customersByStatusAccount")
    @PreAuthorize("hasRole('ADMIN')")
    public CustomersDto allCustomers(
            @RequestParam("statusAccount") String statusAccount,
            @RequestParam(required = false) String sortOrder,
            @RequestParam(required = false) int page,
            @RequestParam(required = false) int size) {
        return preSignUpService.getCustomersBy(statusAccount, sortOrder, page, size);
    }

    @PutMapping("/updateCustomersById/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PreSignUp> updateCustomer(@PathVariable("id") String id, @RequestBody PreSignUp customer) {
        PreSignUp updatedCustomer = preSignUpService.updateCustomer(id, customer);
        return new ResponseEntity<>(updatedCustomer, HttpStatus.OK);
    }

    @PostMapping("/createAccount")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> createAccount(@RequestBody PreSignUp preSignUp) {

        preSignUpService.createAccount(preSignUp);
        return ResponseEntity.ok("Account created successfully.");
    }

    @DeleteMapping("/deletePresignup/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deletePresignup(@PathVariable String id) {
        preSignUpService.deletePresignup(id);
    }

    @DeleteMapping("/deleteAccount")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void deleteAccount(
            @RequestParam  String idUser,
            @RequestParam  String username,
            @RequestParam  String idPresignup){
        preSignUpService.deleteAccountById(idUser, username, idPresignup);
    }

    @DeleteMapping("/deleteRole_user/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> deleteUser(@PathVariable String userId) {
        try {
            userService.deleteUserRoleById(userId);
            return ResponseEntity.ok("User deleted successfully.");
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found.");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error to delete user.");
        }
    }

    @DeleteMapping("/deletePersonalDetails/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> deletePersonalDetailsById(@PathVariable String id) {
        try {
            personalDetailsService.deletePersonalDetailsById(id);
            return ResponseEntity.ok("Personal details deleted successfully.");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error to delete personal details.");
        }
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> updateStatusAccount(
            @PathVariable String id,
            @RequestParam String newStatusAccount) throws Exception {
            preSignUpService.updateStatusAccount(id, newStatusAccount);
            return ResponseEntity.ok("Status account update");
    }

    @GetMapping("/getusers")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getUserByUsername(@RequestParam String username) {
        Optional<User> user = userService.findByUsername(username);
        if (user.isPresent()) {
            return ResponseEntity.ok(user.get());
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
    }

    @GetMapping("/user-role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getUserRole(@RequestParam String username) {
        try {
            ERole userRole = userService.getUserRoleByUsername(username);
            return ResponseEntity.ok(userRole);
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new MessageResponse("Usuario no encontrado"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new MessageResponse("Error al obtener el rol del usuario"));
        }
    }
    @PostMapping("/change-role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateUserRole(@RequestParam String username, @RequestParam String roleName) {
        try {
            String message = userService.updateUserRoleByUsername(username, roleName);
            return ResponseEntity.ok(new MessageResponse(message));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new MessageResponse("Usuario o rol no encontrado"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new MessageResponse("Error al actualizar el rol del usuario"));
        }
    }
    
}
