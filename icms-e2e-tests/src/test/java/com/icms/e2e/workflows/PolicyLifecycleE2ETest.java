
package com.icms.e2e.workflows;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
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

class PolicyLifecycleE2ETest {

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldCompletePolicyLifecycleWorkflow() throws Exception {

        // 1. Generate unique customer test data
        String email = "e2e.policy."
                + UUID.randomUUID().toString().substring(0, 8)
                + "@icms.test";

        String password = "Password@123";

        String phone = String.valueOf(
                ThreadLocalRandom.current()
                        .nextLong(1_000_000_000L, 10_000_000_000L)
        );

        // 2. Register customer
        Response registerResponse = ApiClient.request()
                .body(Map.of(
                        "email", email,
                        "password", password
                ))
                .post("/api/auth/register");

        assertThat(registerResponse.statusCode())
                .as("Customer registration response: %s",
                        registerResponse.asString())
                .isEqualTo(201);

     // 3. Create a cookie-aware HTTP client for customer authentication
        CookieManager cookieManager =
                new CookieManager(null, CookiePolicy.ACCEPT_ALL);

        HttpClient customerHttpClient = HttpClient.newBuilder()
                .cookieHandler(cookieManager)
                .build();

        // 4. Login customer
        String loginPayload = objectMapper.writeValueAsString(
                Map.of(
                        "email", email,
                        "password", password
                )
        );

        HttpRequest loginRequest = HttpRequest.newBuilder()
                .uri(URI.create(E2eConfig.BASE_URL + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(loginPayload))
                .build();

        HttpResponse<String> loginResponse = customerHttpClient.send(
                loginRequest,
                HttpResponse.BodyHandlers.ofString()
        );

        assertThat(loginResponse.statusCode())
                .as("Customer login response: %s", loginResponse.body())
                .isEqualTo(200);

        JsonNode loginJson = objectMapper.readTree(loginResponse.body());

        String customerToken = loginJson.path("accessToken").asText();

        assertThat(customerToken).isNotBlank();

        String initialRefreshToken =
                getCookieValue(cookieManager, "refreshToken");

        assertThat(initialRefreshToken).isNotBlank();

        // 4. Create customer profile
        Response customerResponse =
                ApiClient.authenticatedRequest(customerToken)
                        .body(Map.of(
                                "firstName", "E2E",
                                "lastName", "PolicyCustomer",
                                "email", email,
                                "phone", phone,
                                "dateOfBirth", LocalDate.now()
                                        .minusYears(25).toString(),
                                "address", "Chennai, Tamil Nadu"
                        ))
                        .post("/api/customers");

        assertThat(customerResponse.statusCode())
                .as("Customer profile creation response: %s",
                        customerResponse.asString())
                .isEqualTo(201);

        assertThat(customerResponse.jsonPath()
                .getBoolean("success")).isTrue();

        long customerId = customerResponse.jsonPath()
                .getLong("data.id");

        assertThat(customerId).isPositive();

     // 5. Obtain XSRF token
        HttpRequest csrfRequest = HttpRequest.newBuilder()
                .uri(URI.create(E2eConfig.BASE_URL + "/api/auth/csrf"))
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

            // Customer account is not linked yet.
            // Retry only for CustomerLinkPendingException (409).
            if (refreshResponse.statusCode() != 409) {
                break;
            }

            Thread.sleep(E2eConfig.POLL_INTERVAL_MILLIS);
        }

        assertThat(refreshResponse)
                .as("Customer account should be linked before timeout")
                .isNotNull();

        assertThat(refreshResponse.statusCode())
                .as("Last refresh response: %s", refreshResponse.body())
                .isEqualTo(200);

        // Use refreshed token containing the linked customer ID
        JsonNode refreshJson = objectMapper.readTree(refreshResponse.body());

        customerToken = refreshJson.path("accessToken").asText();

        assertThat(customerToken).isNotBlank();

        // Verify refresh-token rotation
        String rotatedRefreshToken =
                getCookieValue(cookieManager, "refreshToken");

        assertThat(rotatedRefreshToken)
                .isNotBlank()
                .isNotEqualTo(initialRefreshToken);

        // 6. Login admin using environment variables
        String adminEmail = System.getenv("E2E_ADMIN_EMAIL");
        String adminPassword = System.getenv("E2E_ADMIN_PASSWORD");

        assertThat(adminEmail)
                .as("E2E_ADMIN_EMAIL environment variable")
                .isNotBlank();

        assertThat(adminPassword)
                .as("E2E_ADMIN_PASSWORD environment variable")
                .isNotBlank();

        Response adminLoginResponse = ApiClient.request()
                .body(Map.of(
                        "email", adminEmail,
                        "password", adminPassword
                ))
                .post("/api/auth/login");

        assertThat(adminLoginResponse.statusCode())
                .as("Admin login response: %s",
                        adminLoginResponse.asString())
                .isEqualTo(200);

        assertThat(adminLoginResponse.jsonPath()
                .getString("role")).isEqualTo("ADMIN");

        String adminToken = adminLoginResponse.jsonPath()
                .getString("accessToken");

        assertThat(adminToken).isNotBlank();

        // 7. Customer creates policy
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusYears(1);

        Response createPolicyResponse =
                ApiClient.authenticatedRequest(customerToken)
                        .body(Map.of(
                                "customerId", customerId,
                                "policyType", "HEALTH",
                                "premiumAmount", BigDecimal.valueOf(12000),
                                "coverageAmount", BigDecimal.valueOf(500000),
                                "startDate", startDate.toString(),
                                "endDate", endDate.toString()
                        ))
                        .post("/api/policies");

        assertThat(createPolicyResponse.statusCode())
                .as("Policy creation response: %s",
                        createPolicyResponse.asString())
                .isEqualTo(201);

        assertThat(createPolicyResponse.jsonPath()
                .getBoolean("success")).isTrue();

        long policyId = createPolicyResponse.jsonPath()
                .getLong("data.id");

        assertThat(policyId).isPositive();

        assertThat(createPolicyResponse.jsonPath()
                .getString("data.status"))
                .isEqualTo("WAITING_FOR_ACTIVATION");

        // 8. Admin activates policy using Java HttpClient
        HttpRequest activateRequest = HttpRequest.newBuilder()
                .uri(URI.create(
                        E2eConfig.BASE_URL
                                + "/api/policies/"
                                + policyId
                                + "/activate"))
                .header("Authorization", "Bearer " + adminToken)
                .header("Accept", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> activateResponse =
                httpClient.send(
                        activateRequest,
                        HttpResponse.BodyHandlers.ofString());

        assertThat(activateResponse.statusCode())
                .as("Policy activation response: %s",
                        activateResponse.body())
                .isEqualTo(200);

        JsonNode activationJson =
                objectMapper.readTree(activateResponse.body());

        assertThat(activationJson.path("data").path("status").asText())
                .isEqualTo("ACTIVE");

        // 9. Customer requests policy update using Java HttpClient
        String updatePayload = """
                {
                    "policyType": "HEALTH",
                    "premiumAmount": 15000,
                    "coverageAmount": 750000,
                    "startDate": "%s",
                    "endDate": "%s"
                }
                """.formatted(startDate, endDate);

        HttpRequest updateRequest = HttpRequest.newBuilder()
                .uri(URI.create(
                        E2eConfig.BASE_URL
                                + "/api/policies/"
                                + policyId))
                .header("Authorization", "Bearer " + customerToken)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(updatePayload))
                .build();

        HttpResponse<String> updateResponse =
                httpClient.send(
                        updateRequest,
                        HttpResponse.BodyHandlers.ofString());

        assertThat(updateResponse.statusCode())
                .as("Policy update response: %s",
                        updateResponse.body())
                .isEqualTo(200);

        JsonNode updateJson =
                objectMapper.readTree(updateResponse.body());

        assertThat(updateJson.path("data").path("status").asText())
                .isEqualTo("UPDATE_REQUESTED");

        // 10. Admin approves policy update using Java HttpClient
        HttpRequest approveRequest = HttpRequest.newBuilder()
                .uri(URI.create(
                        E2eConfig.BASE_URL
                                + "/api/policies/"
                                + policyId
                                + "/approve-update"))
                .header("Authorization", "Bearer " + adminToken)
                .header("Accept", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> approveResponse =
                httpClient.send(
                        approveRequest,
                        HttpResponse.BodyHandlers.ofString());

        assertThat(approveResponse.statusCode())
                .as("Policy approval response: %s",
                        approveResponse.body())
                .isEqualTo(200);

        JsonNode approveJson =
                objectMapper.readTree(approveResponse.body());

        assertThat(approveJson.path("data").path("status").asText())
                .isEqualTo("ACTIVE");

        assertThat(approveJson.path("data")
                .path("premiumAmount").decimalValue())
                .isEqualByComparingTo("15000");

        assertThat(approveJson.path("data")
                .path("coverageAmount").decimalValue())
                .isEqualByComparingTo("750000");
     // 11. Verify final policy state using Java HttpClient

        HttpRequest getPolicyRequest = HttpRequest.newBuilder()
                .uri(URI.create(
                        E2eConfig.BASE_URL
                                + "/api/policies/"
                                + policyId))
                .header("Authorization", "Bearer " + customerToken)
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> getPolicyResponse =
                httpClient.send(
                        getPolicyRequest,
                        HttpResponse.BodyHandlers.ofString());

        assertThat(getPolicyResponse.statusCode())
                .as("Final policy retrieval response: %s",
                        getPolicyResponse.body())
                .isEqualTo(200);

        JsonNode policyJson =
                objectMapper.readTree(getPolicyResponse.body());

        assertThat(policyJson.path("data").path("status").asText())
                .isEqualTo("ACTIVE");

        assertThat(policyJson.path("data")
                .path("premiumAmount").decimalValue())
                .isEqualByComparingTo("15000");

        assertThat(policyJson.path("data")
                .path("coverageAmount").decimalValue())
                .isEqualByComparingTo("750000");
    }
    private String getCookieValue(
            CookieManager cookieManager,
            String cookieName
    ) {

        return cookieManager.getCookieStore()
                .getCookies()
                .stream()
                .filter(cookie -> cookie.getName().equals(cookieName))
                .findFirst()
                .map(HttpCookie::getValue)
                .orElse(null);
    }
}
