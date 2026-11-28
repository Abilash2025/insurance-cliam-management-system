package com.icms.auth.dto;

import com.icms.auth.entity.Role;

public class LoginResponse {

    private String accessToken;
    private String tokenType;
    private Long userId;
    private String email;
    private Role role;

    public LoginResponse(
            String accessToken,
            String tokenType,
            Long userId,
            String email,
            Role role
    ) {
        this.accessToken = accessToken;
        this.tokenType = tokenType;
        this.userId = userId;
        this.email = email;
        this.role = role;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }
}