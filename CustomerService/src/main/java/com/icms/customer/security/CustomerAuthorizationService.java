package com.icms.customer.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class CustomerAuthorizationService {

	public boolean canCreateCustomer(
	        String requestedEmail,
	        Authentication authentication) {

	    if (hasRole(authentication, "ADMIN")) {
	        return true;
	    }

	    if (!hasRole(authentication, "CUSTOMER")) {
	        return false;
	    }

	    if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
	        return false;
	    }

	    Long customerId = jwt.getClaim("customerId");

	    // A customer who already has a profile
	    // cannot create another one.
	    if (customerId != null) {
	        return false;
	    }

	    String authenticatedEmail = jwt.getClaimAsString("email");

	    if (authenticatedEmail == null || requestedEmail == null) {
	        return false;
	    }

	    return authenticatedEmail.equalsIgnoreCase(
	            requestedEmail.trim()
	    );
	}
	
    public boolean canAccessCustomer(
            Long customerId,
            Authentication authentication) {

        if (hasRole(authentication, "ADMIN")) {
            return true;
        }

        if (!hasRole(authentication, "CUSTOMER")) {
            return false;
        }

        if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
            return false;
        }

        Long authenticatedCustomerId =
                jwt.getClaim("customerId");

        if (authenticatedCustomerId == null) {
            return false;
        }

        return authenticatedCustomerId.equals(customerId);
    }

    private boolean hasRole(
            Authentication authentication,
            String role) {

        return authentication != null
                && authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_" + role));
    }
}