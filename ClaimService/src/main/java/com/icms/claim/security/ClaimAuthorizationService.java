package com.icms.claim.security;

import com.icms.claim.entity.Claim;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class ClaimAuthorizationService {

	public boolean canAccess(Claim claim, Authentication authentication) {

		if (hasRole(authentication, "ADMIN")) {
			return true;
		}

		if (hasRole(authentication, "CLAIMS_OFFICER")) {
			return true;
		}

		if (!hasRole(authentication, "CUSTOMER")) {
			return false;
		}

		if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
			return false;
		}

		Long customerId = jwt.getClaim("customerId");

		return customerId != null && customerId.equals(claim.getCustomerId());
	}

	public boolean canCreateForCustomer(Long customerId, Authentication authentication) {

		if (hasRole(authentication, "ADMIN")) {
			return true;
		}

		if (!hasRole(authentication, "CUSTOMER")) {
			return false;
		}

		if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
			return false;
		}

		String customerIdClaim = jwt.getClaimAsString("customerId");

		if (customerIdClaim == null) {
			return false;
		}

		try {
			return Long.valueOf(customerIdClaim).equals(customerId);
		} catch (NumberFormatException ex) {
			return false;
		}
	}

	private boolean hasRole(Authentication authentication, String role) {

		return authentication != null && authentication.getAuthorities().stream()
				.anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
	}
}