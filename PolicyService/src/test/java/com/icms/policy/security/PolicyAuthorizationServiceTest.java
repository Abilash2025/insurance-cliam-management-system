package com.icms.policy.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import com.icms.policy.entity.Policy;

@ExtendWith(MockitoExtension.class)
class PolicyAuthorizationServiceTest {

    private PolicyAuthorizationService
            authorizationService;

    @Mock
    private Authentication authentication;

    @Mock
    private Jwt jwt;

    private Policy policy;

    @BeforeEach
    void setUp() {

        authorizationService =
                new PolicyAuthorizationService();

        policy = new Policy();

        policy.setId(1L);
        policy.setCustomerId(100L);
    }

    @Test
    void adminCanAccessAnyPolicy() {

        mockRole("ADMIN");

        assertTrue(
                authorizationService.canAccessPolicy(
                        policy,
                        authentication
                )
        );
    }

    @Test
    void claimsOfficerCanAccessAnyPolicy() {

        mockRole("CLAIMS_OFFICER");

        assertTrue(
                authorizationService.canAccessPolicy(
                        policy,
                        authentication
                )
        );
    }

    @Test
    void customerCanAccessOwnPolicy() {

        mockCustomer(100L);

        assertTrue(
                authorizationService.canAccessPolicy(
                        policy,
                        authentication
                )
        );
    }

    @Test
    void customerCannotAccessAnotherCustomersPolicy() {

        mockCustomer(200L);

        assertFalse(
                authorizationService.canAccessPolicy(
                        policy,
                        authentication
                )
        );
    }

    @Test
    void unauthenticatedUserCannotAccessPolicy() {

        assertFalse(
                authorizationService.canAccessPolicy(
                        policy,
                        null
                )
        );
    }

    @Test
    void adminCanCreatePolicyForAnyCustomer() {

        mockRole("ADMIN");

        assertTrue(
                authorizationService.canCreatePolicy(
                        200L,
                        authentication
                )
        );
    }

    @Test
    void customerCanCreateOwnPolicy() {

        mockCustomer(100L);

        assertTrue(
                authorizationService.canCreatePolicy(
                        100L,
                        authentication
                )
        );
    }

    @Test
    void customerCannotCreatePolicyForAnotherCustomer() {

        mockCustomer(100L);

        assertFalse(
                authorizationService.canCreatePolicy(
                        200L,
                        authentication
                )
        );
    }

    @Test
    void claimsOfficerCannotCreatePolicy() {

        mockRole("CLAIMS_OFFICER");

        assertFalse(
                authorizationService.canCreatePolicy(
                        100L,
                        authentication
                )
        );
    }

    @Test
    void customerCanRequestUpdateForOwnPolicy() {

        mockCustomer(100L);

        assertTrue(
                authorizationService.canRequestUpdate(
                        policy,
                        authentication
                )
        );
    }

    @Test
    void customerCannotRequestUpdateForAnotherCustomer() {

        mockCustomer(200L);

        assertFalse(
                authorizationService.canRequestUpdate(
                        policy,
                        authentication
                )
        );
    }

    @Test
    void adminCannotRequestCustomerUpdate() {

        mockRole("ADMIN");

        assertFalse(
                authorizationService.canRequestUpdate(
                        policy,
                        authentication
                )
        );
    }

    @Test
    void claimsOfficerCannotRequestCustomerUpdate() {

        mockRole("CLAIMS_OFFICER");

        assertFalse(
                authorizationService.canRequestUpdate(
                        policy,
                        authentication
                )
        );
    }

    @Test
    void missingCustomerIdClaimDeniesCustomerAccess() {

        mockRole("CUSTOMER");

        when(authentication.getPrincipal())
                .thenReturn(jwt);

        when(jwt.getClaim("customerId"))
                .thenReturn(null);

        assertFalse(
                authorizationService.canAccessPolicy(
                        policy,
                        authentication
                )
        );
    }

    private void mockCustomer(Long customerId) {

        mockRole("CUSTOMER");

        when(authentication.getPrincipal())
                .thenReturn(jwt);

        when(jwt.getClaim("customerId"))
                .thenReturn(customerId);
    }

    private void mockRole(String role) {

        GrantedAuthority authority =
                () -> "ROLE_" + role;

        doReturn(List.of(authority))
                .when(authentication)
                .getAuthorities();
    }
}