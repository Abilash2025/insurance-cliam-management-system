package com.icms.auth.security;

import com.icms.auth.entity.Role;
import com.icms.auth.entity.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.Date;

class JwtServiceTest {

    private JwtService jwtService;

    private static final String SECRET =
            "1234567890123456789012345678901234567890123456789012345678901234";

    @BeforeEach
    void setUp() {

        jwtService = new JwtService(
                SECRET,
                3600000
        );
    }

    @Test
    void generateTokenSuccessfully() {

        User user = new User();

        user.setId(1L);
        user.setEmail("customer@gmail.com");
        user.setRole(Role.CUSTOMER);
        user.setCustomerId(25L);

        String token = jwtService.generateToken(user);

        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    @Test
    void generatedTokenContainsExpectedClaims() {

        User user = new User();

        user.setId(1L);
        user.setEmail("customer@gmail.com");
        user.setRole(Role.CUSTOMER);
        user.setCustomerId(25L);

        String token = jwtService.generateToken(user);

        Jws<Claims> parsedToken =
                Jwts.parser()
                        .verifyWith(getSecretKey())
                        .build()
                        .parseSignedClaims(token);

        Claims claims = parsedToken.getPayload();

        assertEquals("1", claims.getSubject());

        assertEquals(
                "customer@gmail.com",
                claims.get("email", String.class)
        );

        assertEquals(
                "CUSTOMER",
                claims.get("role", String.class)
        );
        
        assertEquals(
                25L,
                claims.get("customerId", Long.class)
        );

        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());
    }

    @Test
    void generatedTokenUsesHs256() {

        User user = new User();

        user.setId(1L);
        user.setEmail("customer@gmail.com");
        user.setRole(Role.CUSTOMER);
        user.setCustomerId(25L);


        String token = jwtService.generateToken(user);

        Jws<Claims> parsedToken =
                Jwts.parser()
                        .verifyWith(getSecretKey())
                        .build()
                        .parseSignedClaims(token);

        assertEquals(
                "HS256",
                parsedToken.getHeader().getAlgorithm()
        );
    }

    @Test
    void generatedTokenHasOneHourExpiration() {

        User user = new User();

        user.setId(1L);
        user.setEmail("customer@gmail.com");
        user.setRole(Role.CUSTOMER);
        user.setCustomerId(25L);


        String token = jwtService.generateToken(user);


        Jws<Claims> parsedToken =
                Jwts.parser()
                        .verifyWith(getSecretKey())
                        .build()
                        .parseSignedClaims(token);

        Claims claims = parsedToken.getPayload();

        long issuedAt =
                claims.getIssuedAt().getTime();

        long expiration =
                claims.getExpiration().getTime();

        long actualLifetime =
                expiration - issuedAt;

        assertEquals(
                3600000L,
                actualLifetime
        );

      
    }
    
    
    @Test
    void isTokenValidReturnsFalseForExpiredToken() {
        long now = System.currentTimeMillis();

        String expiredToken = Jwts.builder()
                .subject("15")
                .claim("email", "customer@gmail.com")
                .claim("role", Role.CUSTOMER.name())
                .issuedAt(new Date(now - 120_000))
                .expiration(new Date(now - 60_000))
                .signWith(getSecretKey(), Jwts.SIG.HS256)
                .compact();

        assertFalse(jwtService.isTokenValid(expiredToken));
    }

    @Test
    void isTokenValidReturnsFalseForTokenSignedWithDifferentSecret() {
        SecretKey differentKey = Keys.hmacShaKeyFor(
                "a-different-secret-key-that-is-at-least-32-bytes-long"
                        .getBytes(StandardCharsets.UTF_8)
        );

        String token = Jwts.builder()
                .subject("15")
                .claim("email", "customer@gmail.com")
                .claim("role", Role.CUSTOMER.name())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(differentKey, Jwts.SIG.HS256)
                .compact();

        assertFalse(jwtService.isTokenValid(token));
    }

    @Test
    void isTokenValidReturnsFalseForMalformedToken() {
        assertFalse(jwtService.isTokenValid("this-is-not-a-valid-jwt"));
    }

    private SecretKey getSecretKey() {

        return (SecretKey) ReflectionTestUtils.getField(
                jwtService,
                "secretKey"
        );
    }
}