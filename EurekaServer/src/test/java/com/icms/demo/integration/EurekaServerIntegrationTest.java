package com.icms.demo.integration;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "eureka.client.register-with-eureka=false",
        "eureka.client.fetch-registry=false",
        "eureka.server.enable-self-preservation=false",
        "eureka.server.use-read-only-response-cache=false"
    }
)
class EurekaServerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private static final String TEST_APP = "ICMS-TEST-SERVICE";

    private static final String TEST_INSTANCE =
            "ICMS-TEST-SERVICE:test-instance";

    private String baseUrl() {
        return "http://localhost:" + port;
    }

    private HttpResponse<String> sendRequest(
            String method,
            String endpoint,
            String body) throws Exception {

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl() + endpoint))
                .header("Accept", "application/json");

        if (body != null) {
            builder.header("Content-Type", "application/json")
                    .method(
                            method,
                            HttpRequest.BodyPublishers.ofString(body)
                    );
        } else {
            builder.method(
                    method,
                    HttpRequest.BodyPublishers.noBody()
            );
        }

        return httpClient.send(
                builder.build(),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private String createInstancePayload() {

        return """
                {
                  "instance": {
                    "instanceId": "%s",
                    "hostName": "localhost",
                    "app": "%s",
                    "ipAddr": "127.0.0.1",
                    "status": "UP",
                    "port": {
                      "$": 8089,
                      "@enabled": "true"
                    },
                    "securePort": {
                      "$": 443,
                      "@enabled": "false"
                    },
                    "dataCenterInfo": {
                      "@class": "com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo",
                      "name": "MyOwn"
                    },
                    "leaseInfo": {
                      "renewalIntervalInSecs": 30,
                      "durationInSecs": 90
                    }
                  }
                }
                """.formatted(TEST_INSTANCE, TEST_APP);
    }

    private void registerTestService() throws Exception {

        HttpResponse<String> response = sendRequest(
                "POST",
                "/eureka/apps/" + TEST_APP,
                createInstancePayload()
        );

        assertEquals(204, response.statusCode());
    }

    @Test
    void shouldDisplayEurekaDashboard() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl() + "/"))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Eureka"));
    }

    @Test
    void shouldNotRegisterItself() throws Exception {

        HttpResponse<String> response = sendRequest(
                "GET",
                "/eureka/apps",
                null
        );

        assertEquals(200, response.statusCode());

        assertFalse(
                response.body().contains("EUREKA-SERVER"),
                "Eureka Server should not register itself"
        );
    }

    @Test
    void shouldRegisterAndDiscoverService() throws Exception {

        registerTestService();

        HttpResponse<String> response = sendRequest(
                "GET",
                "/eureka/apps/" + TEST_APP,
                null
        );

        assertEquals(200, response.statusCode());

        JsonNode result = objectMapper.readTree(response.body());

        JsonNode application = result.path("application");

        assertEquals(
                TEST_APP,
                application.path("name").asText()
        );

        JsonNode instances = application.path("instance");

        if (instances.isObject()) {
            assertEquals(
                    TEST_INSTANCE,
                    instances.path("instanceId").asText()
            );
        } else {
            assertTrue(
                    instances.isArray(),
                    "Expected instance to be an object or array"
            );

            assertTrue(
                    containsInstance(instances, TEST_INSTANCE),
                    "Registered instance should be discoverable"
            );
        }
    }

    @Test
    void shouldDeregisterService() throws Exception {

        registerTestService();

        HttpResponse<String> deleteResponse = sendRequest(
                "DELETE",
                "/eureka/apps/" + TEST_APP + "/" + TEST_INSTANCE,
                null
        );

        assertTrue(
                deleteResponse.statusCode() == 200
                        || deleteResponse.statusCode() == 204,
                "Unexpected deregistration response: "
                        + deleteResponse.statusCode()
        );

        HttpResponse<String> discoveryResponse = sendRequest(
                "GET",
                "/eureka/apps/" + TEST_APP + "/" + TEST_INSTANCE,
                null
        );

        assertEquals(404, discoveryResponse.statusCode());
    }

    private boolean containsInstance(
            JsonNode instances,
            String instanceId) {

        for (JsonNode instance : instances) {

            if (instanceId.equals(
                    instance.path("instanceId").asText())) {

                return true;
            }
        }

        return false;
    }
}