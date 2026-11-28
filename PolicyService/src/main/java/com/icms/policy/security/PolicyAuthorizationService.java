package com.icms.policy.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import com.icms.policy.entity.Policy;

@Service
public class PolicyAuthorizationService {

    public boolean canAccessPolicy(
            Policy policy,
            Authentication authentication
    ) {

        if (hasRole(authentication, "ADMIN")) {
            return true;
        }

        if (hasRole(authentication, "CLAIMS_OFFICER")) {
            return true;
        }

        if (!hasRole(authentication, "CUSTOMER")) {
            return false;
        }

        Long authenticatedCustomerId =
                extractCustomerId(authentication);

        if (authenticatedCustomerId == null) {
            return false;
        }

        return authenticatedCustomerId.equals(
                policy.getCustomerId()
        );
    }

    public boolean canCreatePolicy(
            Long customerId,
            Authentication authentication
    ) {

        if (hasRole(authentication, "ADMIN")) {
            return true;
        }

        if (!hasRole(authentication, "CUSTOMER")) {
            return false;
        }

        Long authenticatedCustomerId =
                extractCustomerId(authentication);

        if (authenticatedCustomerId == null) {
            return false;
        }

        return authenticatedCustomerId.equals(customerId);
    }

    public boolean canRequestUpdate(
            Policy policy,
            Authentication authentication
    ) {

        if (!hasRole(authentication, "CUSTOMER")) {
            return false;
        }

        Long authenticatedCustomerId =
                extractCustomerId(authentication);

        if (authenticatedCustomerId == null) {
            return false;
        }

        return authenticatedCustomerId.equals(
                policy.getCustomerId()
        );
    }

    private Long extractCustomerId(
            Authentication authentication
    ) {

        if (authentication == null) {
            return null;
        }

        if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
            return null;
        }

        return jwt.getClaim("customerId");
    }

    private boolean hasRole(
            Authentication authentication,
            String role
    ) {

        return authentication != null
                && authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_" + role)
                        );
    }
}