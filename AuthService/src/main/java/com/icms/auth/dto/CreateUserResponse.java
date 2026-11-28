package com.icms.auth.dto;

import com.icms.auth.entity.Role;

public class CreateUserResponse {

    private final Long id;
    private final Long customerId;
    private final String email;
    private final Role role;
    private final boolean enabled;

    public CreateUserResponse(
            Long id,
            Long customerId,
            String email,
            Role role,
            boolean enabled
    ) {
        this.id = id;
        this.customerId = customerId;
        this.email = email;
        this.role = role;
        this.enabled = enabled;
    }

    public Long getId() {
        return id;
    }

    public Long getCustomerId() {
        return customerId;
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