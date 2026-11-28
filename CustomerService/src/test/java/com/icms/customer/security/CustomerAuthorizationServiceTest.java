package com.icms.customer.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomerAuthorizationServiceTest {

    private CustomerAuthorizationService authorizationService;

    @BeforeEach
    void setUp() {
        authorizationService = new CustomerAuthorizationService();
    }

    // ============================================================
    // GET / ACCESS CUSTOMER
    // ============================================================

    @Test
    void adminShouldAccessAnyCustomer() {

        Authentication authentication =
                authentication("ROLE_ADMIN", null);

        boolean result = authorizationService.canAccessCustomer(
                100L,
                authentication
        );

        assertTrue(result);
    }

    @Test
    void customerShouldAccessOwnCustomer() {

        Authentication authentication = authenticationWithJwt(
                "ROLE_CUSTOMER",
                100L,
                "john@example.com"
        );

        boolean result = authorizationService.canAccessCustomer(
                100L,
                authentication
        );

        assertTrue(result);
    }

    @Test
    void customerShouldNotAccessAnotherCustomer() {

        Authentication authentication = authenticationWithJwt(
                "ROLE_CUSTOMER",
                100L,
                "john@example.com"
        );

        boolean result = authorizationService.canAccessCustomer(
                200L,
                authentication
        );

        assertFalse(result);
    }

    @Test
    void customerShouldBeDeniedWhenCustomerIdIsMissing() {

        Authentication authentication = authenticationWithJwt(
                "ROLE_CUSTOMER",
                null,
                "john@example.com"
        );

        boolean result = authorizationService.canAccessCustomer(
                100L,
                authentication
        );

        assertFalse(result);
    }


    @Test
    void customerShouldBeDeniedWhenPrincipalIsNotJwt() {

        Authentication authentication = mock(Authentication.class);

        doReturn(List.of(
                new SimpleGrantedAuthority("ROLE_CUSTOMER")
        )).when(authentication).getAuthorities();

        doReturn("john@example.com")
                .when(authentication).getPrincipal();

        boolean result = authorizationService.canAccessCustomer(
                100L,
                authentication
        );

        assertFalse(result);
    }


    @Test
    void authenticationWithNoAuthoritiesShouldBeDenied() {

        Authentication authentication = mock(Authentication.class);

        when(authentication.getAuthorities())
                .thenReturn(List.of());

        when(authentication.getPrincipal())
                .thenReturn(
                        Jwt.withTokenValue("test-token")
                                .header("alg", "HS256")
                                .subject("101")
                                .claim("customerId", 100L)
                                .issuedAt(Instant.now())
                                .expiresAt(
                                        Instant.now().plusSeconds(3600)
                                )
                                .build()
                );

        boolean result = authorizationService.canAccessCustomer(
                100L,
                authentication
        );

        assertFalse(result);
    }

    @Test
    void claimsOfficerShouldNotAccessCustomerProfile() {

        Authentication authentication = authenticationWithJwt(
                "ROLE_CLAIMS_OFFICER",
                100L,
                "officer@example.com"
        );

        boolean result = authorizationService.canAccessCustomer(
                100L,
                authentication
        );

        assertFalse(result);
    }

    @Test
    void nullAuthenticationShouldBeDenied() {

        boolean result = authorizationService.canAccessCustomer(
                100L,
                null
        );

        assertFalse(result);
    }

    // ============================================================
    // CREATE CUSTOMER
    // ============================================================

    @Test
    void adminShouldBeAllowedToCreateAnyCustomer() {

        Authentication authentication =
                authentication("ROLE_ADMIN", null);

        boolean result = authorizationService.canCreateCustomer(
                "someone@example.com",
                authentication
        );

        assertTrue(result);
    }

    @Test
    void customerShouldCreateOwnProfileWhenCustomerIdIsNull() {

        Authentication authentication = authenticationWithJwt(
                "ROLE_CUSTOMER",
                null,
                "john@example.com"
        );

        boolean result = authorizationService.canCreateCustomer(
                "john@example.com",
                authentication
        );

        assertTrue(result);
    }

    @Test
    void customerShouldCreateOwnProfileWhenEmailCaseDiffers() {

        Authentication authentication = authenticationWithJwt(
                "ROLE_CUSTOMER",
                null,
                "john@example.com"
        );

        boolean result = authorizationService.canCreateCustomer(
                "JOHN@EXAMPLE.COM",
                authentication
        );

        assertTrue(result);
    }

    @Test
    void customerShouldCreateOwnProfileWhenRequestedEmailHasWhitespace() {

        Authentication authentication = authenticationWithJwt(
                "ROLE_CUSTOMER",
                null,
                "john@example.com"
        );

        boolean result = authorizationService.canCreateCustomer(
                "  john@example.com  ",
                authentication
        );

        assertTrue(result);
    }

    @Test
    void customerShouldNotCreateProfileForAnotherEmail() {

        Authentication authentication = authenticationWithJwt(
                "ROLE_CUSTOMER",
                null,
                "john@example.com"
        );

        boolean result = authorizationService.canCreateCustomer(
                "jane@example.com",
                authentication
        );

        assertFalse(result);
    }

    @Test
    void customerShouldNotCreateAnotherProfileWhenAlreadyLinked() {

        Authentication authentication = authenticationWithJwt(
                "ROLE_CUSTOMER",
                100L,
                "john@example.com"
        );

        boolean result = authorizationService.canCreateCustomer(
                "john@example.com",
                authentication
        );

        assertFalse(result);
    }

    @Test
    void claimsOfficerShouldNotCreateCustomer() {

        Authentication authentication = authenticationWithJwt(
                "ROLE_CLAIMS_OFFICER",
                null,
                "officer@example.com"
        );

        boolean result = authorizationService.canCreateCustomer(
                "john@example.com",
                authentication
        );

        assertFalse(result);
    }

    @Test
    void customerShouldNotCreateProfileWhenJwtEmailIsMissing() {

        Authentication authentication = authenticationWithJwt(
                "ROLE_CUSTOMER",
                null,
                null
        );

        boolean result = authorizationService.canCreateCustomer(
                "john@example.com",
                authentication
        );

        assertFalse(result);
    }

    @Test
    void customerShouldNotCreateProfileWhenRequestEmailIsNull() {

        Authentication authentication = authenticationWithJwt(
                "ROLE_CUSTOMER",
                null,
                "john@example.com"
        );

        boolean result = authorizationService.canCreateCustomer(
                null,
                authentication
        );

        assertFalse(result);
    }

    @Test
    void nullAuthenticationShouldNotCreateCustomer() {

        boolean result = authorizationService.canCreateCustomer(
                "john@example.com",
                null
        );

        assertFalse(result);
    }

    // ============================================================
    // HELPER METHODS
    // ============================================================

    private Authentication authentication(
            String role,
            Long customerId) {

        Authentication authentication = mock(Authentication.class);

        doReturn(
                List.of(
                        new SimpleGrantedAuthority(role)
                )
        ).when(authentication).getAuthorities();

        return authentication;
    }

    private Authentication authenticationWithJwt(
            String role,
            Long customerId,
            String email) {

        Authentication authentication = mock(Authentication.class);

        Jwt.Builder builder = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject("101")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600));

        if (customerId != null) {
            builder.claim("customerId", customerId);
        }

        if (email != null) {
            builder.claim("email", email);
        }

        Jwt jwt = builder.build();

        doReturn(
                List.of(
                        new SimpleGrantedAuthority(role)
                )
        ).when(authentication).getAuthorities();

        doReturn(jwt)
                .when(authentication)
                .getPrincipal();

        return authentication;
    }
}