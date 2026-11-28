package com.icms.e2e.config;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

public final class ApiClient {

    private ApiClient() {
    }

    public static RequestSpecification request() {
        return RestAssured.given()
                .baseUri(E2eConfig.BASE_URL)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .log()
                .ifValidationFails();
    }

    public static RequestSpecification authenticatedRequest(String token) {
        return request()
                .header("Authorization", "Bearer " + token);
    }
}
