
package com.icms.e2e.workflows;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import com.icms.e2e.config.E2eConfig;

class RefreshTokenReplayE2ETest {

    private final CookieManager cookieManager =
            new CookieManager(null, CookiePolicy.ACCEPT_ALL);

    private final HttpClient httpClient =
            HttpClient.newBuilder()
                    .cookieHandler(cookieManager)
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

    // Does not automatically attach cookies.
    // Used to deliberately replay the original refresh token.
    private final HttpClient manualHttpClient =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldRevokeEntireTokenFamilyWhenRefreshTokenIsReplayed()
            throws Exception {

        // -------------------------------------------------
        // 1. Login and capture original refresh token
        // -------------------------------------------------

        String email = System.getenv("E2E_ADMIN_EMAIL");
        String password = System.getenv("E2E_ADMIN_PASSWORD");

        assertThat(email).isNotBlank();
        assertThat(password).isNotBlank();

        String loginPayload = objectMapper.writeValueAsString(
                Map.of(
                        "email", email,
                        "password", password
                )
        );

        HttpResponse<String> loginResponse =
                sendPost("/api/auth/login", loginPayload, null);

        assertThat(loginResponse.statusCode()).isEqualTo(200);

        String originalRefreshToken =
                getCookieValue("refreshToken");

        assertThat(originalRefreshToken).isNotBlank();

        // -------------------------------------------------
        // 2. Obtain XSRF token
        // -------------------------------------------------

        HttpResponse<String> csrfResponse =
                sendGet("/api/auth/csrf");

        assertThat(csrfResponse.statusCode()).isEqualTo(204);

        String xsrfToken = getCookieValue("XSRF-TOKEN");

        assertThat(xsrfToken).isNotBlank();

        // -------------------------------------------------
        // 3. Refresh once successfully
        // -------------------------------------------------

        HttpResponse<String> firstRefreshResponse =
                sendPost(
                        "/api/auth/refresh",
                        null,
                        xsrfToken
                );

        assertThat(firstRefreshResponse.statusCode())
                .isEqualTo(200);

        String rotatedRefreshToken =
                getCookieValue("refreshToken");

        assertThat(rotatedRefreshToken)
                .isNotBlank()
                .isNotEqualTo(originalRefreshToken);

        // -------------------------------------------------
        // 4. Replay the original refresh token
        // -------------------------------------------------

        HttpResponse<String> replayResponse =
                sendRefreshWithExplicitCookies(
                        originalRefreshToken,
                        xsrfToken
                );

        assertThat(replayResponse.statusCode())
                .isEqualTo(401);

        // -------------------------------------------------
        // 5. Verify the rotated token is also invalid
        // -------------------------------------------------

        HttpResponse<String> rotatedTokenResponse =
                sendRefreshWithExplicitCookies(
                        rotatedRefreshToken,
                        xsrfToken
                );

        assertThat(rotatedTokenResponse.statusCode())
                .isEqualTo(401);
    }

    // -------------------------------------------------
    // HTTP helpers
    // -------------------------------------------------

    private HttpResponse<String> sendGet(String path)
            throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(E2eConfig.BASE_URL + path))
                .header("Accept", "application/json")
                .GET()
                .build();

        return httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private HttpResponse<String> sendPost(
            String path,
            String payload,
            String xsrfToken
    ) throws Exception {

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(E2eConfig.BASE_URL + path))
                .header("Accept", "application/json");

        if (payload != null) {
            builder.header("Content-Type", "application/json");
            builder.POST(
                    HttpRequest.BodyPublishers.ofString(payload)
            );
        } else {
            builder.POST(HttpRequest.BodyPublishers.noBody());
        }

        if (xsrfToken != null) {
            builder.header("X-XSRF-TOKEN", xsrfToken);
        }

        return httpClient.send(
                builder.build(),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private HttpResponse<String> sendRefreshWithExplicitCookies(
            String refreshToken,
            String xsrfToken
    ) throws Exception {

        String cookieHeader =
                "refreshToken=" + refreshToken
                + "; XSRF-TOKEN=" + xsrfToken;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        E2eConfig.BASE_URL + "/api/auth/refresh"
                ))
                .header("Accept", "application/json")
                .header("Cookie", cookieHeader)
                .header("X-XSRF-TOKEN", xsrfToken)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        return manualHttpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private String getCookieValue(String cookieName) {

        return cookieManager.getCookieStore()
                .getCookies()
                .stream()
                .filter(cookie -> cookie.getName().equals(cookieName))
                .findFirst()
                .map(java.net.HttpCookie::getValue)
                .orElse(null);
    }
}
