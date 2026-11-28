
package com.icms.e2e.workflows;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.icms.e2e.config.E2eConfig;

class AuthenticationLifecycleE2ETest {

    private final CookieManager cookieManager =
            new CookieManager(null, CookiePolicy.ACCEPT_ALL);

    private final HttpClient httpClient = HttpClient.newBuilder()
            .cookieHandler(cookieManager)
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldCompleteLoginRefreshAndLogoutLifecycle() throws Exception {

        String adminEmail = System.getenv("E2E_ADMIN_EMAIL");
        String adminPassword = System.getenv("E2E_ADMIN_PASSWORD");

        assertThat(adminEmail).isNotBlank();
        assertThat(adminPassword).isNotBlank();

        // 1. Login
        String loginPayload = objectMapper.writeValueAsString(
                Map.of(
                        "email", adminEmail,
                        "password", adminPassword
                )
        );

        HttpResponse<String> loginResponse = sendPost(
                "/api/auth/login",
                loginPayload,
                null
        );

        assertThat(loginResponse.statusCode())
                .as("Admin login: %s", loginResponse.body())
                .isEqualTo(200);

        JsonNode loginJson = objectMapper.readTree(loginResponse.body());

        assertThat(loginJson.path("role").asText())
                .isEqualTo("ADMIN");

        assertThat(loginJson.path("accessToken").asText())
                .isNotBlank();

        String initialRefreshToken = getCookieValue("refreshToken");

        assertThat(initialRefreshToken).isNotBlank();
        
        System.out.println("Login Status: " + loginResponse.statusCode());
        System.out.println("Login Headers: " + loginResponse.headers().map());

        // 2. Obtain XSRF token
        HttpResponse<String> csrfResponse = sendGet("/api/auth/csrf");

        System.out.println("CSRF Status: " + csrfResponse.statusCode());
        System.out.println("CSRF Body: " + csrfResponse.body());
        System.out.println("CSRF Headers: " + csrfResponse.headers().map());
        
        assertThat(csrfResponse.statusCode()).isEqualTo(204);

        String xsrfToken = getCookieValue("XSRF-TOKEN");

        assertThat(xsrfToken).isNotBlank();

        // 3. Refresh session
        HttpResponse<String> refreshResponse = sendPost(
                "/api/auth/refresh",
                null,
                xsrfToken
        );

        assertThat(refreshResponse.statusCode())
                .as("Token refresh: %s", refreshResponse.body())
                .isEqualTo(200);

        JsonNode refreshJson = objectMapper.readTree(refreshResponse.body());

        assertThat(refreshJson.path("accessToken").asText())
                .isNotBlank();

        assertThat(refreshJson.path("role").asText())
                .isEqualTo("ADMIN");

        String rotatedRefreshToken = getCookieValue("refreshToken");

        assertThat(rotatedRefreshToken)
                .isNotBlank()
                .isNotEqualTo(initialRefreshToken);

        // 4. Logout
        HttpResponse<String> logoutResponse = sendPost(
                "/api/auth/logout",
                null,
                xsrfToken
        );

        assertThat(logoutResponse.statusCode()).isEqualTo(204);

        assertThat(logoutResponse.headers()
                .firstValue("Set-Cookie"))
                .isPresent();

        assertThat(logoutResponse.headers()
                .firstValue("Set-Cookie").orElse(""))
                .contains("Max-Age=0")
                .contains("HttpOnly")
                .contains("Path=/api/auth");

        // 5. Verify refresh is rejected after logout
        HttpResponse<String> postLogoutRefreshResponse = sendPost(
                "/api/auth/refresh",
                null,
                xsrfToken
        );

        assertThat(postLogoutRefreshResponse.statusCode())
                .as("Refresh after logout: %s",
                        postLogoutRefreshResponse.body())
                .isEqualTo(401);
    }

    private HttpResponse<String> sendGet(String path) throws Exception {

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
                .header("Accept", "application/json")
                .POST(
                        payload == null
                                ? HttpRequest.BodyPublishers.noBody()
                                : HttpRequest.BodyPublishers.ofString(payload)
                );

        if (payload != null) {
            builder.header("Content-Type", "application/json");
        }

        if (xsrfToken != null) {
            builder.header("X-XSRF-TOKEN", xsrfToken);
        }

        return httpClient.send(
                builder.build(),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private String getCookieValue(String cookieName) {

        return cookieManager.getCookieStore()
                .getCookies()
                .stream()
                .filter(cookie -> cookie.getName().equals(cookieName))
                .map(java.net.HttpCookie::getValue)
                .findFirst()
                .orElse(null);
    }
}
