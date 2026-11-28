package com.icms.claim.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.GrantedAuthority;

import com.icms.claim.entity.Claim;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ClaimAuthorizationServiceTest {

    private ClaimAuthorizationService authorizationService;

    @BeforeEach
    void setUp() {
        authorizationService = new ClaimAuthorizationService();
    }


    // ============================================================
    // canAccess
    // ============================================================

    @Test
    void shouldAllowAdminToAccessAnyClaim() {

        Authentication authentication =
                authenticationWithRole("ADMIN");

        boolean result =
                authorizationService.canAccess(
                        claimWithCustomerId(1L),
                        authentication
                );

        assertTrue(result);
    }


    @Test
    void shouldAllowClaimsOfficerToAccessAnyClaim() {

        Authentication authentication =
                authenticationWithRole("CLAIMS_OFFICER");

        boolean result =
                authorizationService.canAccess(
                        claimWithCustomerId(1L),
                        authentication
                );

        assertTrue(result);
    }


    @Test
    void shouldAllowCustomerToAccessOwnClaim() {

        Authentication authentication =
                customerAuthentication(1L);

        boolean result =
                authorizationService.canAccess(
                        claimWithCustomerId(1L),
                        authentication
                );

        assertTrue(result);
    }


    @Test
    void shouldDenyCustomerFromAccessingAnotherCustomersClaim() {

        Authentication authentication =
                customerAuthentication(1L);

        boolean result =
                authorizationService.canAccess(
                        claimWithCustomerId(2L),
                        authentication
                );

        assertFalse(result);
    }


    @Test
    void shouldDenyUnknownRole() {

        Authentication authentication =
                authenticationWithRole("UNKNOWN");

        boolean result =
                authorizationService.canAccess(
                        claimWithCustomerId(1L),
                        authentication
                );

        assertFalse(result);
    }


    @Test
    void shouldDenyWhenAuthenticationIsNull() {

        boolean result =
                authorizationService.canAccess(
                        claimWithCustomerId(1L),
                        null
                );

        assertFalse(result);
    }


    @Test
    void shouldDenyCustomerWhenJwtDoesNotContainCustomerId() {

        Authentication authentication =
                customerAuthenticationWithoutCustomerId();

        boolean result =
                authorizationService.canAccess(
                        claimWithCustomerId(1L),
                        authentication
                );

        assertFalse(result);
    }



    // ============================================================
    // canCreateForCustomer
    // ============================================================

    @Test
    void shouldAllowAdminToCreateClaimForAnyCustomer() {

        Authentication authentication =
                authenticationWithRole("ADMIN");

        boolean result =
                authorizationService.canCreateForCustomer(
                        999L,
                        authentication
                );

        assertTrue(result);
    }


    @Test
    void shouldAllowCustomerToCreateClaimForOwnCustomer() {

        Authentication authentication =
                customerAuthentication(1L);

        boolean result =
                authorizationService.canCreateForCustomer(
                        1L,
                        authentication
                );

        assertTrue(result);
    }


    @Test
    void shouldDenyCustomerFromCreatingClaimForAnotherCustomer() {

        Authentication authentication =
                customerAuthentication(1L);

        boolean result =
                authorizationService.canCreateForCustomer(
                        2L,
                        authentication
                );

        assertFalse(result);
    }


    @Test
    void shouldDenyClaimsOfficerFromCreatingClaim() {

        Authentication authentication =
                authenticationWithRole("CLAIMS_OFFICER");

        boolean result =
                authorizationService.canCreateForCustomer(
                        1L,
                        authentication
                );

        assertFalse(result);
    }


    @Test
    void shouldDenyCustomerWhenCreatingClaimWithoutCustomerIdClaim() {

        Authentication authentication =
                customerAuthenticationWithoutCustomerId();

        boolean result =
                authorizationService.canCreateForCustomer(
                        1L,
                        authentication
                );

        assertFalse(result);
    }


    @Test
    void shouldDenyCustomerWhenCreatingClaimWithInvalidCustomerIdClaim() {

        Authentication authentication =
                customerAuthenticationWithCustomerId("invalid");

        boolean result =
                authorizationService.canCreateForCustomer(
                        1L,
                        authentication
                );

        assertFalse(result);
    }


    @Test
    void shouldDenyWhenAuthenticationIsNullForCreate() {

        boolean result =
                authorizationService.canCreateForCustomer(
                        1L,
                        null
                );

        assertFalse(result);
    }
    
    
    @Test
    void shouldDenyCustomerWhenPrincipalIsNotJwtForAccess() {

        Authentication authentication = mock(Authentication.class);

        doReturn(
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
        ).when(authentication).getAuthorities();

        doReturn("customer-user").when(authentication).getPrincipal();

        boolean result = authorizationService.canAccess(
                claimWithCustomerId(1L),
                authentication
        );

        assertFalse(result);
    }


    @Test
    void shouldDenyCustomerWhenPrincipalIsNotJwtForCreate() {

        Authentication authentication = mock(Authentication.class);

        doReturn(
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
        ).when(authentication).getAuthorities();

        doReturn("customer-user").when(authentication).getPrincipal();

        boolean result = authorizationService.canCreateForCustomer(
                1L,
                authentication
        );

        assertFalse(result);
    }
    



    // ============================================================
    // TEST HELPERS
    // ============================================================

    private Authentication authenticationWithRole(String role) {

        Authentication authentication =
                mock(Authentication.class);

        List<GrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + role)
        );

        doReturn(authorities)
                .when(authentication)
                .getAuthorities();

        return authentication;
    }


    private Authentication customerAuthentication(Long customerId) {

        Authentication authentication =
                mock(Authentication.class);

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .claim("customerId", customerId)
                .claim("role", "CUSTOMER")
                .subject("1")
                .build();

        doReturn(
                List.of(
                        new SimpleGrantedAuthority("ROLE_CUSTOMER")
                )
        )
                .when(authentication)
                .getAuthorities();

        when(authentication.getPrincipal())
                .thenReturn(jwt);

        return authentication;
    }

    private Authentication customerAuthenticationWithCustomerId(
            String customerId) {

        Authentication authentication =
                mock(Authentication.class);

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .claim("customerId", customerId)
                .claim("role", "CUSTOMER")
                .subject("1")
                .build();

        doReturn(
                List.of(
                        new SimpleGrantedAuthority("ROLE_CUSTOMER")
                )
        )
                .when(authentication)
                .getAuthorities();

        when(authentication.getPrincipal())
                .thenReturn(jwt);

        return authentication;
    }

    private Authentication customerAuthenticationWithoutCustomerId() {

        Authentication authentication =
                mock(Authentication.class);

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .claim("role", "CUSTOMER")
                .subject("1")
                .build();

        doReturn(
                List.of(
                        new SimpleGrantedAuthority("ROLE_CUSTOMER")
                )
        )
                .when(authentication)
                .getAuthorities();

        when(authentication.getPrincipal())
                .thenReturn(jwt);

        return authentication;
    }

    private Claim claimWithCustomerId(Long customerId) {

        Claim claim = new Claim();
        claim.setCustomerId(customerId);

        return claim;
    }
}