package com.icms.auth.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.icms.auth.dto.CreateUserRequest;
import com.icms.auth.dto.CreateUserResponse;
import com.icms.auth.service.AuthServiceImpl;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/users")
public class AdminController {

    private final AuthServiceImpl authService;

    public AdminController(AuthServiceImpl authService) {
        this.authService = authService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CreateUserResponse> createUser(
            @Valid @RequestBody CreateUserRequest request
    ) {

        CreateUserResponse response =
                authService.createUser(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}