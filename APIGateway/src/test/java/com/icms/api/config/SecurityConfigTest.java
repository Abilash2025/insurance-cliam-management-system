package com.icms.api.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import reactor.core.publisher.Mono;

class SecurityConfigTest {

    private SecurityConfig securityConfig;

    @BeforeEach
    void setUp() {
        securityConfig = new SecurityConfig();
    }

    @Test
    void customerRoleIsConvertedToRoleCustomer() {

        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .claim("sub", "1")
                .claim("email", "customer@gmail.com")
                .claim("role", "CUSTOMER")
                .claim("customerId", 25L)
                .build();

        Mono<AbstractAuthenticationToken> result =
                securityConfig.jwtAuthenticationConverter().convert(jwt);

        Authentication authentication = result.block();

        assertTrue(authentication instanceof JwtAuthenticationToken);

        List<String> authorities = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        assertEquals(List.of("ROLE_CUSTOMER"), authorities);
    }

    @Test
    void adminRoleIsConvertedToRoleAdmin() {

        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .claim("sub", "2")
                .claim("email", "admin@icms.com")
                .claim("role", "ADMIN")
                .build();

        Authentication authentication =
                securityConfig.jwtAuthenticationConverter()
                        .convert(jwt)
                        .block();

        assertEquals(
                "ROLE_ADMIN",
                authentication.getAuthorities()
                        .iterator()
                        .next()
                        .getAuthority()
        );
    }

    @Test
    void claimsOfficerRoleIsConvertedToRoleClaimsOfficer() {

        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .claim("sub", "3")
                .claim("email", "officer@icms.com")
                .claim("role", "CLAIMS_OFFICER")
                .build();

        Authentication authentication =
                securityConfig.jwtAuthenticationConverter()
                        .convert(jwt)
                        .block();

        assertEquals(
                "ROLE_CLAIMS_OFFICER",
                authentication.getAuthorities()
                        .iterator()
                        .next()
                        .getAuthority()
        );
    }

    @Test
    void missingRoleProducesNoAuthorities() {

        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .claim("sub", "1")
                .claim("email", "customer@gmail.com")
                .build();

        Authentication authentication =
                securityConfig.jwtAuthenticationConverter()
                        .convert(jwt)
                        .block();

        assertTrue(authentication.getAuthorities().isEmpty());
    }
}