package com.icms.api.integration;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.web.reactive.server.WebTestClient;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@AutoConfigureWebTestClient
class SecurityIntegrationTest {

    private static final String SECRET =
            "test-only-secret-key-for-api-gateway-integration-tests-1234567890";

    @Autowired
    private WebTestClient webTestClient;

    private String generateToken(String role) {

        SecretKey key = Keys.hmacShaKeyFor(
                SECRET.getBytes(StandardCharsets.UTF_8)
        );

        Instant now = Instant.now();

        return Jwts.builder()
                .subject("test-user")
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(3600)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    @Test
    void anonymousUserCannotAccessAdminEndpoint() {

        webTestClient.get()
                .uri("/api/admin/users")
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void customerCannotAccessAdminEndpoint() {

        String token = generateToken("CUSTOMER");

        webTestClient.get()
                .uri("/api/admin/users")
                .headers(headers ->
                        headers.setBearerAuth(token)
                )
                .exchange()
                .expectStatus()
                .isForbidden();
    }

    @Test
    void claimsOfficerCannotAccessAdminEndpoint() {

        String token = generateToken("CLAIMS_OFFICER");

        webTestClient.get()
                .uri("/api/admin/users")
                .headers(headers ->
                        headers.setBearerAuth(token)
                )
                .exchange()
                .expectStatus()
                .isForbidden();
    }

    @Test
    void adminCanPassAuthorizationForAdminEndpoint() {

        String token = generateToken("ADMIN");

        webTestClient.get()
                .uri("/api/admin/users")
                .headers(headers ->
                        headers.setBearerAuth(token)
                )
                .exchange()
                .expectStatus()
                .value(status -> {
                    assertNotEquals(401, status);
                    assertNotEquals(403, status);
                });
    }

    @Test
    void anonymousUserCannotAccessCustomerEndpoint() {

        webTestClient.get()
                .uri("/api/customers")
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }
}