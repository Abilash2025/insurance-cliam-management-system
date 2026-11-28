package com.icms.demo.integration;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
class ConfigServerIntegrationTest {

    private static final Path GIT_REPOSITORY =
            createGitRepository();

    @LocalServerPort
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private final ObjectMapper objectMapper = new ObjectMapper();

    @DynamicPropertySource
    static void configureProperties(
            DynamicPropertyRegistry registry) {

        registry.add(
                "spring.cloud.config.server.git.uri",
                () -> GIT_REPOSITORY.toUri().toString()
        );

        registry.add(
                "spring.cloud.config.server.git.default-label",
                () -> "main"
        );

        registry.add(
                "spring.cloud.config.server.git.clone-on-start",
                () -> true
        );

        registry.add(
                "eureka.client.enabled",
                () -> false
        );

        registry.add(
                "eureka.client.register-with-eureka",
                () -> false
        );

        registry.add(
                "eureka.client.fetch-registry",
                () -> false
        );
    }

    private static Path createGitRepository() {

        try {

            Path repository = Files.createTempDirectory(
                    "icms-config-test-"
            );

            // Global configuration
            writeFile(
                    repository.resolve("application.yml"),
                    """
                    app:
                      shared-value: global-config
                    """
            );

            // Customer service configuration
            writeFile(
                    repository.resolve("customer-service.yml"),
                    """
                    server:
                      port: 8081

                    app:
                      name: customer-service
                      environment: base
                    """
            );

            // Customer service DEV profile
            writeFile(
                    repository.resolve("customer-service-dev.yml"),
                    """
                    app:
                      environment: dev
                      feature-enabled: true
                    """
            );

            // Policy service configuration
            writeFile(
                    repository.resolve("policy-service.yml"),
                    """
                    server:
                      port: 8082

                    app:
                      name: policy-service
                      environment: base
                    """
            );

            // Initialize Git repository
            try (Git git = Git.init()
                    .setDirectory(repository.toFile())
                    .setInitialBranch("main")
                    .call()) {

                git.add()
                        .addFilepattern(".")
                        .call();

                git.commit()
                        .setMessage("Initial test configuration")
                        .setAuthor("ICMS Test", "test@icms.com")
                        .call();
            }

            return repository;

        } catch (IOException | GitAPIException e) {

            throw new ExceptionInInitializerError(e);
        }
    }

    private static void writeFile(
            Path path,
            String content) throws IOException {

        Files.writeString(path, content);
    }

    private JsonNode getConfiguration(String endpoint) {

        try {

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + port + endpoint
                    ))
                    .GET()
                    .build();

            HttpResponse<String> response =
                    httpClient.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            assertEquals(
                    200,
                    response.statusCode(),
                    "Unexpected response: " + response.body()
            );

            assertNotNull(response.body());

            return objectMapper.readTree(response.body());

        } catch (Exception e) {

            throw new RuntimeException(
                    "Failed to retrieve configuration: " + endpoint,
                    e
            );
        }
    }

    private boolean containsProperty(
            JsonNode environment,
            String key,
            String expectedValue) {

        JsonNode propertySources =
                environment.path("propertySources");

        for (JsonNode propertySource : propertySources) {

            JsonNode source = propertySource.path("source");

            if (expectedValue.equals(
                    source.path(key).asText(null))) {

                return true;
            }
        }

        return false;
    }

    @Test
    void shouldRetrieveApplicationConfiguration() {

        JsonNode response =
                getConfiguration("/application/default");

        assertTrue(
                containsProperty(
                        response,
                        "app.shared-value",
                        "global-config"
                )
        );
    }

    @Test
    void shouldRetrieveCustomerServiceConfiguration() {

        JsonNode response =
                getConfiguration("/customer-service/default");

        assertTrue(
                containsProperty(
                        response,
                        "app.name",
                        "customer-service"
                )
        );

        assertTrue(
                containsProperty(
                        response,
                        "app.environment",
                        "base"
                )
        );
    }

    @Test
    void shouldRetrieveProfileSpecificConfiguration() {

        JsonNode response =
                getConfiguration("/customer-service/dev");

        assertTrue(
                containsProperty(
                        response,
                        "app.environment",
                        "dev"
                )
        );

        assertTrue(
                containsProperty(
                        response,
                        "app.feature-enabled",
                        "true"
                )
        );
    }

    @Test
    void shouldRetrievePolicyServiceConfiguration() {

        JsonNode response =
                getConfiguration("/policy-service/default");

        assertTrue(
                containsProperty(
                        response,
                        "app.name",
                        "policy-service"
                )
        );

        assertTrue(
                containsProperty(
                        response,
                        "app.environment",
                        "base"
                )
        );
    }

    @Test
    void shouldReturnGlobalConfigurationForUnknownApplication() {

        JsonNode response =
                getConfiguration("/unknown-service/default");

        assertTrue(
                containsProperty(
                        response,
                        "app.shared-value",
                        "global-config"
                )
        );
    }

    @Test
    void shouldFallbackToDefaultConfigurationForUnknownProfile() {

        JsonNode response =
                getConfiguration("/customer-service/qa");

        assertTrue(
                containsProperty(
                        response,
                        "app.environment",
                        "base"
                )
        );
    }
}