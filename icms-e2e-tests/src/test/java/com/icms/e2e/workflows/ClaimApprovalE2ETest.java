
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

class ClaimApprovalE2ETest {

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldCompleteClaimApprovalWorkflow() throws Exception {

        // 1. Generate unique customer test data
        String email = "e2e.claim."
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
                .as("Customer registration: %s",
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
                .as("Customer login: %s", loginResponse.body())
                .isEqualTo(200);

        JsonNode loginJson = objectMapper.readTree(loginResponse.body());

        String customerToken = loginJson.path("accessToken").asText();

        assertThat(customerToken).isNotBlank();

        String initialRefreshToken =
                getCookieValue(cookieManager, "refreshToken");

        assertThat(initialRefreshToken).isNotBlank();

        // 5. Create customer profile
        Response customerResponse =
                ApiClient.authenticatedRequest(customerToken)
                        .body(Map.of(
                                "firstName", "E2E",
                                "lastName", "ClaimCustomer",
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

        long linkingDeadline = System.nanoTime()
                + E2eConfig.TIMEOUT_SECONDS * 1_000_000_000L;

        while (System.nanoTime() < linkingDeadline) {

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

            // Retry only while customer-account linking is pending.
            if (refreshResponse.statusCode() != 409) {
                break;
            }

            Thread.sleep(E2eConfig.POLL_INTERVAL_MILLIS);
        }

        assertThat(refreshResponse)
                .as("Customer account linking response")
                .isNotNull();

        assertThat(refreshResponse.statusCode())
                .as("Last refresh response: %s", refreshResponse.body())
                .isEqualTo(200);

        // Extract the refreshed access token
        JsonNode refreshJson = objectMapper.readTree(refreshResponse.body());

        customerToken = refreshJson.path("accessToken").asText();

        assertThat(customerToken).isNotBlank();

        // Verify refresh-token rotation
        String rotatedRefreshToken =
                getCookieValue(cookieManager, "refreshToken");

        assertThat(rotatedRefreshToken)
                .isNotBlank()
                .isNotEqualTo(initialRefreshToken);
        // 6. Login admin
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
                .as("Admin login: %s",
                        adminLoginResponse.asString())
                .isEqualTo(200);

        assertThat(adminLoginResponse.jsonPath()
                .getString("role"))
                .isEqualTo("ADMIN");

        String adminToken = adminLoginResponse.jsonPath()
                .getString("accessToken");

        assertThat(adminToken).isNotBlank();

        // 7. Admin creates Claims Officer
        String officerEmail = "e2e.officer."
                + UUID.randomUUID().toString().substring(0, 8)
                + "@icms.test";

        String officerPassword = "ClaimsOfficer@123";

        Response createOfficerResponse =
                ApiClient.authenticatedRequest(adminToken)
                        .body(Map.of(
                                "email", officerEmail,
                                "password", officerPassword,
                                "role", "CLAIMS_OFFICER"
                        ))
                        .post("/api/admin/users");

        assertThat(createOfficerResponse.statusCode())
                .as("Claims Officer creation: %s",
                        createOfficerResponse.asString())
                .isEqualTo(201);

        // 8. Claims Officer logs in
        Response officerLoginResponse = ApiClient.request()
                .body(Map.of(
                        "email", officerEmail,
                        "password", officerPassword
                ))
                .post("/api/auth/login");

        assertThat(officerLoginResponse.statusCode())
                .as("Claims Officer login: %s",
                        officerLoginResponse.asString())
                .isEqualTo(200);

        assertThat(officerLoginResponse.jsonPath()
                .getString("role"))
                .isEqualTo("CLAIMS_OFFICER");

        String officerToken = officerLoginResponse.jsonPath()
                .getString("accessToken");

        assertThat(officerToken).isNotBlank();

        // 9. Customer creates policy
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
                .as("Policy creation: %s",
                        createPolicyResponse.asString())
                .isEqualTo(201);

        long policyId = createPolicyResponse.jsonPath()
                .getLong("data.id");

        assertThat(policyId).isPositive();

        assertThat(createPolicyResponse.jsonPath()
                .getString("data.status"))
                .isEqualTo("WAITING_FOR_ACTIVATION");

        // 10. Admin activates policy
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

        // 11. Customer creates claim
        Response createClaimResponse =
                ApiClient.authenticatedRequest(customerToken)
                        .body(Map.of(
                                "customerId", customerId,
                                "policyId", policyId,
                                "claimType", "MEDICAL",
                                "claimAmount", BigDecimal.valueOf(25000),
                                "description",
                                "E2E automated claim approval test",
                                "incidentDate", LocalDate.now().toString()
                        ))
                        .post("/api/claims");

        assertThat(createClaimResponse.statusCode())
                .as("Claim creation: %s",
                        createClaimResponse.asString())
                .isEqualTo(201);

        assertThat(createClaimResponse.jsonPath()
                .getBoolean("success"))
                .isTrue();

        long claimId = createClaimResponse.jsonPath()
                .getLong("data.id");

        String claimNumber = createClaimResponse.jsonPath()
                .getString("data.claimNumber");

        assertThat(claimId).isPositive();
        assertThat(claimNumber).isNotBlank();

        assertThat(createClaimResponse.jsonPath()
                .getString("data.status"))
                .isEqualTo("SUBMITTED");

        // 12. Customer submits claim for review
        HttpResponse<String> submitResponse = sendPatch(
                "/api/claims/" + claimId + "/submit",
                customerToken
        );

        assertThat(submitResponse.statusCode())
                .as("Claim submission: %s",
                        submitResponse.body())
                .isEqualTo(200);

        JsonNode submitJson =
                objectMapper.readTree(submitResponse.body());

        assertThat(submitJson.path("data")
                .path("status").asText())
                .isEqualTo("UNDER_REVIEW");

        // 13. Claims Officer approves claim
        HttpResponse<String> approveResponse = sendPatch(
                "/api/claims/" + claimId + "/approve",
                officerToken
        );

        assertThat(approveResponse.statusCode())
                .as("Claim approval: %s",
                        approveResponse.body())
                .isEqualTo(200);

        JsonNode approveJson =
                objectMapper.readTree(approveResponse.body());

        assertThat(approveJson.path("data")
                .path("status").asText())
                .isEqualTo("APPROVED");

        // 14. Verify final claim state
        HttpResponse<String> getClaimResponse = sendGet(
                "/api/claims/" + claimId,
                customerToken
        );

        assertThat(getClaimResponse.statusCode())
                .as("Final claim retrieval: %s",
                        getClaimResponse.body())
                .isEqualTo(200);

        JsonNode claimJson =
                objectMapper.readTree(getClaimResponse.body());

        assertThat(claimJson.path("data")
                .path("status").asText())
                .isEqualTo("APPROVED");

        assertThat(claimJson.path("data")
                .path("claimNumber").asText())
                .isEqualTo(claimNumber);

        // 15. Verify notification and email delivery
        boolean notificationFound = false;
        boolean emailFound = false;

        String lastNotificationBody = "";
        String lastMailpitBody = "";

        long notificationDeadline = System.nanoTime()
                + E2eConfig.TIMEOUT_SECONDS * 1_000_000_000L;

        while (System.nanoTime() < notificationDeadline
                && (!notificationFound || !emailFound)) {

            if (!notificationFound) {

                HttpResponse<String> notificationResponse = sendGet(
                        "/api/notifications/customer/" + customerId,
                        customerToken
                );

                lastNotificationBody = notificationResponse.body();

                if (notificationResponse.statusCode() == 200) {

                    JsonNode notificationJson =
                            objectMapper.readTree(
                                    notificationResponse.body());

                    JsonNode notifications =
                            notificationJson.path("data");

                    if (notifications.isArray()) {

                        for (JsonNode notification : notifications) {

                            boolean matchingNotification =
                                    "CLAIM_APPROVED".equals(
                                            notification.path("type")
                                                    .asText())
                                    && email.equals(
                                            notification.path("recipientEmail")
                                                    .asText());

                            if (matchingNotification) {
                                notificationFound = true;
                                break;
                            }
                        }
                    }
                }
            }

            if (!emailFound) {

                HttpResponse<String> mailpitResponse = sendGet(
                        E2eConfig.MAILPIT_BASE_URL
                                + "/api/v1/messages",
                        null
                );

                lastMailpitBody = mailpitResponse.body();

                if (mailpitResponse.statusCode() == 200) {

                    JsonNode mailpitJson =
                            objectMapper.readTree(mailpitResponse.body());

                    JsonNode messages =
                            mailpitJson.path("messages");

                    if (messages.isArray()) {

                        for (JsonNode message : messages) {

                            boolean matchingSubject =
                                    message.path("Subject").asText()
                                            .equals(
                                                "Your insurance claim has been approved"
                                            );

                            boolean matchingRecipient = false;

                            JsonNode recipients =
                                    message.path("To");

                            if (recipients.isArray()) {

                                for (JsonNode recipient : recipients) {

                                    if (email.equals(
                                            recipient.path("Address")
                                                    .asText())) {
                                        matchingRecipient = true;
                                        break;
                                    }
                                }
                            }

                            if (matchingSubject && matchingRecipient) {
                                emailFound = true;
                                break;
                            }
                        }
                    }
                }
            }

            if (!notificationFound || !emailFound) {
                Thread.sleep(E2eConfig.POLL_INTERVAL_MILLIS);
            }
        }

        assertThat(notificationFound)
                .as("CLAIM_APPROVED notification was not found. "
                        + "Last response: %s",
                        lastNotificationBody)
                .isTrue();

        assertThat(emailFound)
                .as("Claim approval email was not found in Mailpit. "
                        + "Last response: %s",
                        lastMailpitBody)
                .isTrue();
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

    private HttpResponse<String> sendGet(
            String urlOrPath,
            String token
    ) throws Exception {

        String url = urlOrPath.startsWith("http")
                ? urlOrPath
                : E2eConfig.BASE_URL + urlOrPath;

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Accept", "application/json")
                .GET();

        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }

        return httpClient.send(
                builder.build(),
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
}
