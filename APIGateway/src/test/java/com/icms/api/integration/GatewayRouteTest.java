package com.icms.api.integration;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;

import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
    properties = {

        "eureka.client.enabled=false",

        "jwt.secret=icms-test-secret-key-at-least-32-bytes-long",

        // Customer Service
        "spring.cloud.gateway.server.webflux.routes[0].id=customer-service",
        "spring.cloud.gateway.server.webflux.routes[0].uri=lb://CUSTOMER-SERVICE",
        "spring.cloud.gateway.server.webflux.routes[0].predicates[0]=Path=/api/customers/**",

        // Policy Service
        "spring.cloud.gateway.server.webflux.routes[1].id=policy-service",
        "spring.cloud.gateway.server.webflux.routes[1].uri=lb://POLICY-SERVICE",
        "spring.cloud.gateway.server.webflux.routes[1].predicates[0]=Path=/api/policies/**",

        // Claim Service
        "spring.cloud.gateway.server.webflux.routes[2].id=claim-service",
        "spring.cloud.gateway.server.webflux.routes[2].uri=lb://CLAIM-SERVICE",
        "spring.cloud.gateway.server.webflux.routes[2].predicates[0]=Path=/api/claims/**",

        // Auth Service
        "spring.cloud.gateway.server.webflux.routes[3].id=auth-service",
        "spring.cloud.gateway.server.webflux.routes[3].uri=lb://AUTH-SERVICE",
        "spring.cloud.gateway.server.webflux.routes[3].predicates[0]=Path=/api/auth/**",

        // Admin Service
        "spring.cloud.gateway.server.webflux.routes[4].id=auth-admin-service",
        "spring.cloud.gateway.server.webflux.routes[4].uri=lb://AUTH-SERVICE",
        "spring.cloud.gateway.server.webflux.routes[4].predicates[0]=Path=/api/admin/users/**"
    }
)
class GatewayRouteTest {

    @Autowired
    private RouteDefinitionLocator routeDefinitionLocator;

    private Map<String, RouteDefinition> getRoutes() {

        List<RouteDefinition> routes =
                Flux.from(routeDefinitionLocator.getRouteDefinitions())
                        .collectList()
                        .block();

        assertNotNull(routes);

        return routes.stream()
                .collect(Collectors.toMap(
                        RouteDefinition::getId,
                        Function.identity()
                ));
    }

    @Test
    void shouldLoadAllFiveGatewayRoutes() {

        Map<String, RouteDefinition> routes = getRoutes();

        assertTrue(routes.containsKey("customer-service"));
        assertTrue(routes.containsKey("policy-service"));
        assertTrue(routes.containsKey("claim-service"));
        assertTrue(routes.containsKey("auth-service"));
        assertTrue(routes.containsKey("auth-admin-service"));

        assertEquals(5, routes.size());
    }

    @Test
    void customerRouteShouldHaveCorrectDestination() {

        RouteDefinition route =
                getRoutes().get("customer-service");

        assertNotNull(route);

        assertEquals(
                "lb://CUSTOMER-SERVICE",
                route.getUri().toString()
        );
    }

    @Test
    void policyRouteShouldHaveCorrectDestination() {

        RouteDefinition route =
                getRoutes().get("policy-service");

        assertNotNull(route);

        assertEquals(
                "lb://POLICY-SERVICE",
                route.getUri().toString()
        );
    }

    @Test
    void claimRouteShouldHaveCorrectDestination() {

        RouteDefinition route =
                getRoutes().get("claim-service");

        assertNotNull(route);

        assertEquals(
                "lb://CLAIM-SERVICE",
                route.getUri().toString()
        );
    }

    @Test
    void authRouteShouldHaveCorrectDestination() {

        RouteDefinition route =
                getRoutes().get("auth-service");

        assertNotNull(route);

        assertEquals(
                "lb://AUTH-SERVICE",
                route.getUri().toString()
        );
    }

    @Test
    void adminRouteShouldHaveCorrectDestination() {

        RouteDefinition route =
                getRoutes().get("auth-admin-service");

        assertNotNull(route);

        assertEquals(
                "lb://AUTH-SERVICE",
                route.getUri().toString()
        );
    }

    @Test
    void customerRouteShouldHaveCorrectPathPredicate() {

        assertRoutePath(
                "customer-service",
                "/api/customers/**"
        );
    }

    @Test
    void policyRouteShouldHaveCorrectPathPredicate() {

        assertRoutePath(
                "policy-service",
                "/api/policies/**"
        );
    }

    @Test
    void claimRouteShouldHaveCorrectPathPredicate() {

        assertRoutePath(
                "claim-service",
                "/api/claims/**"
        );
    }

    @Test
    void authRouteShouldHaveCorrectPathPredicate() {

        assertRoutePath(
                "auth-service",
                "/api/auth/**"
        );
    }

    @Test
    void adminRouteShouldHaveCorrectPathPredicate() {

        assertRoutePath(
                "auth-admin-service",
                "/api/admin/users/**"
        );
    }

    private void assertRoutePath(
            String routeId,
            String expectedPath
    ) {

        RouteDefinition route = getRoutes().get(routeId);

        assertNotNull(route);

        assertTrue(
                route.getPredicates().stream()
                        .anyMatch(predicate ->
                                predicate.getName().equals("Path")
                                        && predicate.getArgs().containsValue(expectedPath)
                        ),
                "Expected path predicate: " + expectedPath
        );
    }
}