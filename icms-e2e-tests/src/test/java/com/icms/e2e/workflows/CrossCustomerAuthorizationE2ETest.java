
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

class CrossCustomerAuthorizationE2ETest {

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldPreventCrossCustomerAccessAndModification() throws Exception {

        // 1. Register and onboard Customer A
        CustomerData customerA = createCustomer("customerA");

        // 2. Register and onboard Customer B
        CustomerData customerB = createCustomer("customerB");

        // 3. Login admin
        String adminEmail = System.getenv("E2E_ADMIN_EMAIL");
        String adminPassword = System.getenv("E2E_ADMIN_PASSWORD");

        assertThat(adminEmail).isNotBlank();
        assertThat(adminPassword).isNotBlank();

        Response adminLoginResponse = ApiClient.request()
                .body(Map.of(
                        "email", adminEmail,
                        "password", adminPassword
                ))
                .post("/api/auth/login");

        assertThat(adminLoginResponse.statusCode())
                .as("Admin login: %s", adminLoginResponse.asString())
                .isEqualTo(200);

        assertThat(adminLoginResponse.jsonPath()
                .getString("role"))
                .isEqualTo("ADMIN");

        String adminToken = adminLoginResponse.jsonPath()
                .getString("accessToken");

        assertThat(adminToken).isNotBlank();

        // 4. Customer A creates a policy
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusYears(1);

        Response createPolicyResponse =
                ApiClient.authenticatedRequest(customerA.token())
                        .body(Map.of(
                                "customerId", customerA.id(),
                                "policyType", "HEALTH",
                                "premiumAmount", BigDecimal.valueOf(12000),
                                "coverageAmount", BigDecimal.valueOf(500000),
                                "startDate", startDate.toString(),
                                "endDate", endDate.toString()
                        ))
                        .post("/api/policies");

        assertThat(createPolicyResponse.statusCode())
                .as("Policy creation: %s",
                        createPolicyResponse.asString())
                .isEqualTo(201);

        long policyId = createPolicyResponse.jsonPath()
                .getLong("data.id");

        assertThat(policyId).isPositive();

        // 5. Admin activates Customer A's policy
        HttpResponse<String> activateResponse = sendPatch(
                "/api/policies/" + policyId + "/activate",
                adminToken
        );

        assertThat(activateResponse.statusCode())
                .as("Policy activation: %s",
                        activateResponse.body())
                .isEqualTo(200);

        JsonNode activationJson =
                objectMapper.readTree(activateResponse.body());

        assertThat(activationJson.path("data")
                .path("status").asText())
                .isEqualTo("ACTIVE");

        // 6. Customer A creates a claim
        Response createClaimResponse =
                ApiClient.authenticatedRequest(customerA.token())
                        .body(Map.of(
                                "customerId", customerA.id(),
                                "policyId", policyId,
                                "claimType", "MEDICAL",
                                "claimAmount", BigDecimal.valueOf(25000),
                                "description",
                                "Cross-customer authorization test",
                                "incidentDate", LocalDate.now().toString()
                        ))
                        .post("/api/claims");

        assertThat(createClaimResponse.statusCode())
                .as("Claim creation: %s",
                        createClaimResponse.asString())
                .isEqualTo(201);

        long claimId = createClaimResponse.jsonPath()
                .getLong("data.id");

        assertThat(claimId).isPositive();

        assertThat(createClaimResponse.jsonPath()
                .getString("data.status"))
                .isEqualTo("SUBMITTED");

        // 7. Customer A can access their own profile
        HttpResponse<String> ownCustomerResponse = sendGet(
                "/api/customers/" + customerA.id(),
                customerA.token()
        );

        assertThat(ownCustomerResponse.statusCode())
                .as("Customer A accessing own profile: %s",
                        ownCustomerResponse.body())
                .isEqualTo(200);

        // 8. Customer A can access their own policy
        HttpResponse<String> ownPolicyResponse = sendGet(
                "/api/policies/" + policyId,
                customerA.token()
        );

        assertThat(ownPolicyResponse.statusCode())
                .as("Customer A accessing own policy: %s",
                        ownPolicyResponse.body())
                .isEqualTo(200);

        // 9. Customer A can access their own claim
        HttpResponse<String> ownClaimResponse = sendGet(
                "/api/claims/" + claimId,
                customerA.token()
        );

        assertThat(ownClaimResponse.statusCode())
                .as("Customer A accessing own claim: %s",
                        ownClaimResponse.body())
                .isEqualTo(200);

        // 10. Customer B cannot access Customer A's profile
        HttpResponse<String> unauthorizedCustomerGet = sendGet(
                "/api/customers/" + customerA.id(),
                customerB.token()
        );

        assertThat(unauthorizedCustomerGet.statusCode())
                .as("Customer B accessing Customer A's profile: %s",
                        unauthorizedCustomerGet.body())
                .isEqualTo(403);

        // 11. Customer B cannot modify Customer A's profile
        String customerUpdatePayload = objectMapper.writeValueAsString(
                Map.of(
                        "firstName", "Unauthorized",
                        "lastName", "Modification",
                        "email", customerA.email(),
                        "phone", customerA.phone(),
                        "dateOfBirth",
                        LocalDate.now().minusYears(25).toString(),
                        "address", "Unauthorized address"
                )
        );

        HttpResponse<String> unauthorizedCustomerUpdate = sendPatch(
                "/api/customers/" + customerA.id(),
                customerB.token(),
                customerUpdatePayload
        );

        assertThat(unauthorizedCustomerUpdate.statusCode())
                .as("Customer B modifying Customer A's profile: %s",
                        unauthorizedCustomerUpdate.body())
                .isEqualTo(403);

        // 12. Customer B cannot access Customer A's policy
        HttpResponse<String> unauthorizedPolicyGet = sendGet(
                "/api/policies/" + policyId,
                customerB.token()
        );

        assertThat(unauthorizedPolicyGet.statusCode())
                .as("Customer B accessing Customer A's policy: %s",
                        unauthorizedPolicyGet.body())
                .isEqualTo(403);

        // 13. Customer B cannot request an update to Customer A's policy
        String policyUpdatePayload = objectMapper.writeValueAsString(
                Map.of(
                        "policyType", "HEALTH",
                        "premiumAmount", 15000,
                        "coverageAmount", 750000,
                        "startDate", startDate.toString(),
                        "endDate", endDate.toString()
                )
        );

        HttpResponse<String> unauthorizedPolicyUpdate = sendPut(
                "/api/policies/" + policyId,
                customerB.token(),
                policyUpdatePayload
        );

        assertThat(unauthorizedPolicyUpdate.statusCode())
                .as("Customer B modifying Customer A's policy: %s",
                        unauthorizedPolicyUpdate.body())
                .isEqualTo(403);

        // 14. Customer B cannot access Customer A's claim
        HttpResponse<String> unauthorizedClaimGet = sendGet(
                "/api/claims/" + claimId,
                customerB.token()
        );

        assertThat(unauthorizedClaimGet.statusCode())
                .as("Customer B accessing Customer A's claim: %s",
                        unauthorizedClaimGet.body())
                .isEqualTo(403);

        // 15. Customer B cannot modify Customer A's claim
        String claimUpdatePayload = objectMapper.writeValueAsString(
                Map.of(
                        "claimType", "MEDICAL",
                        "claimAmount", 30000,
                        "description", "Unauthorized claim modification",
                        "incidentDate", LocalDate.now().toString()
                )
        );

        HttpResponse<String> unauthorizedClaimUpdate = sendPatch(
                "/api/claims/" + claimId,
                customerB.token(),
                claimUpdatePayload
        );

        assertThat(unauthorizedClaimUpdate.statusCode())
                .as("Customer B modifying Customer A's claim: %s",
                        unauthorizedClaimUpdate.body())
                .isEqualTo(403);

        // 16. Verify Customer A's original resources remain unchanged
        HttpResponse<String> finalCustomerResponse = sendGet(
                "/api/customers/" + customerA.id(),
                customerA.token()
        );

        assertThat(finalCustomerResponse.statusCode()).isEqualTo(200);

        JsonNode customerJson =
                objectMapper.readTree(finalCustomerResponse.body());

        assertThat(customerJson.path("data")
                .path("firstName").asText())
                .isEqualTo("E2E");

        HttpResponse<String> finalPolicyResponse = sendGet(
                "/api/policies/" + policyId,
                customerA.token()
        );

        assertThat(finalPolicyResponse.statusCode()).isEqualTo(200);

        JsonNode policyJson =
                objectMapper.readTree(finalPolicyResponse.body());

        assertThat(policyJson.path("data")
                .path("status").asText())
                .isEqualTo("ACTIVE");

        assertThat(policyJson.path("data")
                .path("premiumAmount").decimalValue())
                .isEqualByComparingTo("12000");

        HttpResponse<String> finalClaimResponse = sendGet(
                "/api/claims/" + claimId,
                customerA.token()
        );

        assertThat(finalClaimResponse.statusCode()).isEqualTo(200);

        JsonNode claimJson =
                objectMapper.readTree(finalClaimResponse.body());

        assertThat(claimJson.path("data")
                .path("status").asText())
                .isEqualTo("SUBMITTED");

        assertThat(claimJson.path("data")
                .path("claimAmount").decimalValue())
                .isEqualByComparingTo("25000");
    }
    private CustomerData createCustomer(String prefix) throws Exception {

        // 1. Generate unique customer credentials
        String email = "e2e." + prefix + "."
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
                .as("Registration for %s: %s",
                        email, registerResponse.asString())
                .isEqualTo(201);

        // 3. Create an independent cookie-aware HTTP client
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
                .as("Login for %s: %s", email, loginResponse.body())
                .isEqualTo(200);

        JsonNode loginJson = objectMapper.readTree(loginResponse.body());

        String token = loginJson.path("accessToken").asText();

        assertThat(token).isNotBlank();

        // 5. Create customer profile using the initial access token
        Response customerResponse =
                ApiClient.authenticatedRequest(token)
                        .body(Map.of(
                                "firstName", "E2E",
                                "lastName", prefix,
                                "email", email,
                                "phone", phone,
                                "dateOfBirth",
                                LocalDate.now().minusYears(25).toString(),
                                "address", "Chennai, Tamil Nadu"
                        ))
                        .post("/api/customers");

        assertThat(customerResponse.statusCode())
                .as("Profile creation for %s: %s",
                        email, customerResponse.asString())
                .isEqualTo(201);

        long customerId = customerResponse.jsonPath()
                .getLong("data.id");

        assertThat(customerId).isPositive();

        // 6. Obtain XSRF token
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
                .as("CSRF token generation for %s: %s",
                        email, csrfResponse.body())
                .isEqualTo(204);

        String xsrfToken = getCookieValue(cookieManager, "XSRF-TOKEN");

        assertThat(xsrfToken)
                .as("XSRF cookie for %s", email)
                .isNotBlank();

        String initialRefreshToken =
                getCookieValue(cookieManager, "refreshToken");

        assertThat(initialRefreshToken)
                .as("Refresh token cookie for %s", email)
                .isNotBlank();

        // 7. Wait for asynchronous customer-account linking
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
            // The refresh token must remain valid, so retry.
            if (refreshResponse.statusCode() != 409) {
                break;
            }

            Thread.sleep(E2eConfig.POLL_INTERVAL_MILLIS);
        }

        assertThat(refreshResponse)
                .as("Customer account linking response for %s", email)
                .isNotNull();

        assertThat(refreshResponse.statusCode())
                .as("Last refresh response: %s",
                        refreshResponse.body())
                .isEqualTo(200);

        // 8. Extract the new access token
        JsonNode refreshJson =
                objectMapper.readTree(refreshResponse.body());

        token = refreshJson.path("accessToken").asText();

        assertThat(token).isNotBlank();

        // Verify that the refresh token was rotated.
        String rotatedRefreshToken =
                getCookieValue(cookieManager, "refreshToken");

        assertThat(rotatedRefreshToken)
                .isNotBlank()
                .isNotEqualTo(initialRefreshToken);

        return new CustomerData(customerId, email, phone, token);
    }

    private HttpResponse<String> sendGet(
            String path,
            String token
    ) throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(E2eConfig.BASE_URL + path))
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .GET()
                .build();

        return httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private HttpResponse<String> sendPatch(
            String path,
            String token,
            String payload
    ) throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(E2eConfig.BASE_URL + path))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .method(
                        "PATCH",
                        HttpRequest.BodyPublishers.ofString(payload)
                )
                .build();

        return httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private HttpResponse<String> sendPut(
            String path,
            String token,
            String payload
    ) throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(E2eConfig.BASE_URL + path))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(payload))
                .build();

        return httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }
    
    private HttpResponse<String> sendPatch(
            String path,
            String token
    ) throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(E2eConfig.BASE_URL + path))
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.noBody())
                .build();

        return httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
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

    private record CustomerData(
            long id,
            String email,
            String phone,
            String token
    ) {
    }
}
