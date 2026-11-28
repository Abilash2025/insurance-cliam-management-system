
package com.icms.e2e.workflows;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.icms.e2e.config.ApiClient;
import com.icms.e2e.config.E2eConfig;

import io.restassured.response.Response;

class CustomerOnboardingE2ETest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldCompleteCustomerOnboardingWorkflow()
            throws Exception {

        // Generate unique test data
        String email = "e2e." + UUID.randomUUID()
                .toString().substring(0, 8) + "@icms.test";

        String password = "Password@123";

        String phone = String.valueOf(
                ThreadLocalRandom.current()
                        .nextLong(1_000_000_000L, 10_000_000_000L)
        );

        // 1. Register customer
        Response registerResponse = ApiClient.request()
                .body(Map.of(
                        "email", email,
                        "password", password
                ))
                .post("/api/auth/register");

        assertThat(registerResponse.statusCode())
                .as("Customer registration: %s", registerResponse.asString())
                .isEqualTo(201);

        assertThat(registerResponse.jsonPath().getString("email"))
                .isEqualTo(email);

        assertThat(registerResponse.jsonPath().getString("role"))
                .isEqualTo("CUSTOMER");

        // 2. Create a cookie-aware HTTP client for authentication
        CookieManager cookieManager =
                new CookieManager(null, CookiePolicy.ACCEPT_ALL);

        HttpClient customerHttpClient = HttpClient.newBuilder()
                .cookieHandler(cookieManager)
                .build();

        // 3. Login customer
        String loginPayload = objectMapper.writeValueAsString(
                Map.of(
                        "email", email,
                        "password", password
                )
        );

        HttpRequest loginRequest = HttpRequest.newBuilder()
                .uri(URI.create(
                        E2eConfig.BASE_URL + "/api/auth/login"
                ))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(loginPayload))
                .build();

        HttpResponse<String> loginResponse = customerHttpClient.send(
                loginRequest,
                HttpResponse.BodyHandlers.ofString()
        );

        assertThat(loginResponse.statusCode())
                .as("Customer login: %s", loginResponse.body())
                .isEqualTo(200);

        JsonNode loginJson = objectMapper.readTree(loginResponse.body());

        String customerToken = loginJson.path("accessToken").asText();

        assertThat(customerToken).isNotBlank();

        long userId = loginJson.path("userId").asLong();

        String initialRefreshToken =
                getCookieValue(cookieManager, "refreshToken");

        assertThat(initialRefreshToken).isNotBlank();

        // 4. Create customer profile
        Response customerResponse = ApiClient.authenticatedRequest(customerToken)
                .body(Map.of(
                        "firstName", "E2E",
                        "lastName", "Customer",
                        "email", email,
                        "phone", phone,
                        "dateOfBirth", LocalDate.now()
                                .minusYears(25).toString(),
                        "address", "Chennai, Tamil Nadu"
                ))
                .post("/api/customers");

        assertThat(customerResponse.statusCode())
                .as("Customer profile creation: %s",
                        customerResponse.asString())
                .isEqualTo(201);

        assertThat(customerResponse.jsonPath().getBoolean("success"))
                .isTrue();

        assertThat(customerResponse.jsonPath().getString("data.email"))
                .isEqualTo(email);

        long customerId = customerResponse.jsonPath()
                .getLong("data.id");

        assertThat(customerId).isPositive();

        // 5. Generate CSRF token
        HttpRequest csrfRequest = HttpRequest.newBuilder()
                .uri(URI.create(
                        E2eConfig.BASE_URL + "/api/auth/csrf"
                ))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> csrfResponse = customerHttpClient.send(
                csrfRequest,
                HttpResponse.BodyHandlers.ofString()
        );

        assertThat(csrfResponse.statusCode())
                .as("CSRF token generation: %s", csrfResponse.body())
                .isEqualTo(204);

        String xsrfToken = getCookieValue(cookieManager, "XSRF-TOKEN");

        assertThat(xsrfToken).isNotBlank();

        // 6. Wait for asynchronous customer-account linking
        // 7. Refresh access token after linking
        HttpResponse<String> refreshResponse = null;

        long deadline = System.nanoTime()
                + E2eConfig.TIMEOUT_SECONDS * 1_000_000_000L;

        while (System.nanoTime() < deadline) {

            HttpRequest refreshRequest = HttpRequest.newBuilder()
                    .uri(URI.create(
                            E2eConfig.BASE_URL + "/api/auth/refresh"
                    ))
                    .header("Accept", "application/json")
                    .header("X-XSRF-TOKEN", xsrfToken)
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            refreshResponse = customerHttpClient.send(
                    refreshRequest,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (refreshResponse.statusCode() == 200) {
                break;
            }

            // 409 means customer-account linking is still pending.
            if (refreshResponse.statusCode() != 409) {
                break;
            }

            Thread.sleep(E2eConfig.POLL_INTERVAL_MILLIS);
        }

        assertThat(refreshResponse)
                .as("AuthService should link the customer before timeout")
                .isNotNull();

        assertThat(refreshResponse.statusCode())
                .as("Last refresh response: %s", refreshResponse.body())
                .isEqualTo(200);

        JsonNode refreshJson = objectMapper.readTree(
                refreshResponse.body()
        );

        String refreshedToken = refreshJson.path("accessToken").asText();

        assertThat(refreshedToken).isNotBlank();

        assertThat(refreshJson.path("userId").asLong())
                .isEqualTo(userId);

        assertThat(refreshJson.path("role").asText())
                .isEqualTo("CUSTOMER");

        // 8. Verify refresh-token rotation
        String rotatedRefreshToken =
                getCookieValue(cookieManager, "refreshToken");

        assertThat(rotatedRefreshToken)
                .isNotBlank()
                .isNotEqualTo(initialRefreshToken);
    }

    private String getCookieValue(
            CookieManager cookieManager,
            String cookieName
    ) {
        return cookieManager.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals(cookieName))
                .findFirst()
                .map(HttpCookie::getValue)
                .orElse(null);
    }
}
