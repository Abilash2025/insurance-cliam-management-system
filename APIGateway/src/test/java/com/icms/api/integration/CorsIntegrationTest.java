package com.icms.api.integration;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "spring.cloud.config.enabled=false",
        "spring.cloud.config.import-check.enabled=false",
        "spring.config.import=",
        "eureka.client.enabled=false",

        "jwt.secret=icms-test-secret-key-at-least-32-bytes-long",

        // CORS configuration
        "spring.cloud.gateway.server.webflux.globalcors.cors-configurations.[/**].allowed-origins=http://localhost:5173",
        "spring.cloud.gateway.server.webflux.globalcors.cors-configurations.[/**].allowed-methods=GET,POST,PUT,PATCH,DELETE,OPTIONS",
        "spring.cloud.gateway.server.webflux.globalcors.cors-configurations.[/**].allowed-headers=*",
        "spring.cloud.gateway.server.webflux.globalcors.cors-configurations.[/**].allow-credentials=true",
        "spring.cloud.gateway.server.webflux.globalcors.add-to-simple-url-handler-mapping=true"
    }
)
@AutoConfigureWebTestClient
class CorsIntegrationTest {

    private static final String ALLOWED_ORIGIN =
            "http://localhost:5173";

    private static final String DISALLOWED_ORIGIN =
            "http://localhost:3000";

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void shouldAllowConfiguredOrigin() {

        webTestClient.options()
                .uri("/api/customers/1")
                .header("Origin", ALLOWED_ORIGIN)
                .header("Access-Control-Request-Method", "GET")
                .exchange()
                .expectHeader()
                .valueEquals(
                        "Access-Control-Allow-Origin",
                        ALLOWED_ORIGIN
                );
    }

    @Test
    void shouldRejectDisallowedOrigin() {

        webTestClient.options()
                .uri("/api/customers/1")
                .header("Origin", DISALLOWED_ORIGIN)
                .header("Access-Control-Request-Method", "GET")
                .exchange()
                .expectHeader()
                .doesNotExist("Access-Control-Allow-Origin");
    }

    @Test
    void shouldAllowConfiguredHttpMethods() {

        webTestClient.options()
                .uri("/api/customers/1")
                .header("Origin", ALLOWED_ORIGIN)
                .header("Access-Control-Request-Method", "DELETE")
                .exchange()
                .expectHeader()
                .value(
                        "Access-Control-Allow-Methods",
                        methods -> {
                            assertTrue(methods.contains("GET"));
                            assertTrue(methods.contains("POST"));
                            assertTrue(methods.contains("PUT"));
                            assertTrue(methods.contains("PATCH"));
                            assertTrue(methods.contains("DELETE"));
                            assertTrue(methods.contains("OPTIONS"));
                        }
                );
    }

    @Test
    void shouldAllowCredentials() {

        webTestClient.options()
                .uri("/api/customers/1")
                .header("Origin", ALLOWED_ORIGIN)
                .header("Access-Control-Request-Method", "GET")
                .exchange()
                .expectHeader()
                .valueEquals(
                        "Access-Control-Allow-Credentials",
                        "true"
                );
    }

    @Test
    void shouldHandleOptionsPreflightRequest() {

        webTestClient.options()
                .uri("/api/customers/1")
                .header("Origin", ALLOWED_ORIGIN)
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "Content-Type, Authorization")
                .exchange()
                .expectStatus()
                .is2xxSuccessful()
                .expectHeader()
                .valueEquals(
                        "Access-Control-Allow-Origin",
                        ALLOWED_ORIGIN
                );
    }
}