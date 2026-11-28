package com.icms.auth.dto;

import com.icms.auth.entity.Role;

public class RegisterResponse {

    private Long id;
    private String email;
    private Role role;
    private boolean enabled;

    public RegisterResponse(
            Long id,
            String email,
            Role role,
            boolean enabled
    ) {
        this.id = id;
        this.email = email;
        this.role = role;
        this.enabled = enabled;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public boolean isEnabled() {
        return enabled;
    }
}