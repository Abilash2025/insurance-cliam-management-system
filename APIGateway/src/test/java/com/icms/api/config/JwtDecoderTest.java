package com.icms.api.config;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtDecoderTest {

    private static final String SECRET =
            "icms-test-secret-key-at-least-32-bytes-long";

    private static final String DIFFERENT_SECRET =
            "different-test-secret-key-at-least-32-bytes";

    private SecurityConfig securityConfig;
    private ReactiveJwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() {

        securityConfig = new SecurityConfig();

        ReflectionTestUtils.setField(
                securityConfig,
                "jwtSecret",
                SECRET
        );

        jwtDecoder = securityConfig.jwtDecoder();
    }

    @Test
    void shouldDecodeValidJwt() {

        String token = generateToken(
                SECRET,
                "CUSTOMER",
                Instant.now().plusSeconds(3600)
        );

        Jwt jwt = jwtDecoder.decode(token).block();

        assertNotNull(jwt);
        assertEquals("test-user", jwt.getSubject());
        assertEquals("CUSTOMER", jwt.getClaimAsString("role"));
    }

    @Test
    void shouldRejectExpiredJwt() {

        String token = generateToken(
                SECRET,
                "CUSTOMER",
                Instant.now().minusSeconds(3600)
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token).block()
        );
    }

    @Test
    void shouldRejectJwtWithInvalidSignature() {

        String token = generateToken(
                DIFFERENT_SECRET,
                "CUSTOMER",
                Instant.now().plusSeconds(3600)
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token).block()
        );
    }

    @Test
    void shouldRejectMalformedJwt() {

        String malformedToken = "this-is-not-a-valid-jwt";

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(malformedToken).block()
        );
    }

    @Test
    void shouldDecodeValidJwtWithoutRoleClaim() {

        String token = generateTokenWithoutRole(
                SECRET,
                Instant.now().plusSeconds(3600)
        );

        Jwt jwt = jwtDecoder.decode(token).block();

        assertNotNull(jwt);
        assertNull(jwt.getClaimAsString("role"));
    }

    private String generateToken(
            String secret,
            String role,
            Instant expiration
    ) {

        SecretKey key = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        Instant now = Instant.now();

        return Jwts.builder()
                .subject("test-user")
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    private String generateTokenWithoutRole(
            String secret,
            Instant expiration
    ) {

        SecretKey key = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        Instant now = Instant.now();

        return Jwts.builder()
                .subject("test-user")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }
}