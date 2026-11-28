package com.icms.auth.security;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.icms.auth.config.SecurityConfig;
import com.icms.auth.controller.AuthController;
import com.icms.auth.dto.AuthResult;
import com.icms.auth.dto.LoginRequest;
import com.icms.auth.dto.LoginResponse;
import com.icms.auth.dto.RegisterRequest;
import com.icms.auth.dto.RegisterResponse;
import com.icms.auth.entity.Role;
import com.icms.auth.exception.GlobalExceptionHandler;
import com.icms.auth.service.AuthServiceImpl;
import com.icms.auth.service.RefreshTokenService;
import com.icms.auth.service.RefreshTokenService.IssuedRefreshToken;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AuthController.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        GlobalExceptionHandler.class,
        JwtAuthenticationFilterTest.ProtectedTestController.class
})
class JwtAuthenticationFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private AuthServiceImpl authService;
    
    @MockitoBean
    private RefreshTokenService refreshTokenService;

    private static final String VALID_TOKEN = "valid-test-token";
    private static final String INVALID_TOKEN = "invalid-test-token";
    private static final String EXPIRED_TOKEN = "expired-test-token";

    @BeforeEach
    void setUp() {
        // Configure the mocked JWT service to validate a normal token.
        when(jwtService.isTokenValid(VALID_TOKEN))
                .thenReturn(true);

        when(jwtService.extractUserId(VALID_TOKEN))
                .thenReturn("15");

        // Default role; individual tests override this when needed.
        when(jwtService.extractRole(VALID_TOKEN))
                .thenReturn(Role.CUSTOMER.name());

        // Invalid and expired tokens must fail validation.
        when(jwtService.isTokenValid(INVALID_TOKEN))
                .thenReturn(false);

        when(jwtService.isTokenValid(EXPIRED_TOKEN))
                .thenReturn(false);
    }

    // ---------------------------------------------------------
    // 1. Login without a token
    // ---------------------------------------------------------

    @Test
    void loginWithoutTokenIsNotRejectedForMissingAuthentication()
            throws Exception {

        LoginResponse loginResponse = new LoginResponse(
                VALID_TOKEN,
                "Bearer",
                15L,
                "customer@example.com",
                Role.CUSTOMER
        );
        
        IssuedRefreshToken refreshToken = new RefreshTokenService.IssuedRefreshToken(
                "test-refresh-token",
                UUID.randomUUID(),
                LocalDateTime.now().plusDays(7),
                loginResponse.getUserId()
        );

        AuthResult result = new AuthResult(loginResponse, refreshToken.rawToken(), refreshToken.expiresAt());
        
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(result);

        String requestBody = """
                {
                    "email": "customer@example.com",
                    "password": "Password@123"
                }
                """;

        mockMvc.perform(
                post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tokenType").value("Bearer"))
        .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    // ---------------------------------------------------------
    // 2. Register without a token
    // ---------------------------------------------------------

    @Test
    void registerWithoutTokenIsNotRejectedForMissingAuthentication()
            throws Exception {

        RegisterResponse registerResponse = new RegisterResponse(
                20L,
                "newcustomer@example.com",
                Role.CUSTOMER,
                true
        );

        when(authService.register(any(RegisterRequest.class)))
                .thenReturn(registerResponse);

        String requestBody = """
                {
                    "email": "newcustomer@example.com",
                    "password": "Password@123"
                }
                """;

        mockMvc.perform(
                post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.email")
                .value("newcustomer@example.com"))
        .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    // ---------------------------------------------------------
    // 3. Protected endpoint without a token
    // ---------------------------------------------------------

    @Test
    void protectedEndpointWithoutTokenReturns401()
            throws Exception {

        mockMvc.perform(
                get("/test/protected")
        )
        .andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------
    // 4. Protected endpoint with an invalid token
    // ---------------------------------------------------------

    @Test
    void protectedEndpointWithInvalidTokenReturns401()
            throws Exception {

        mockMvc.perform(
                get("/test/protected")
                        .header(
                                "Authorization",
                                "Bearer " + INVALID_TOKEN
                        )
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    // ---------------------------------------------------------
    // 5. Protected endpoint with an expired token
    // ---------------------------------------------------------

    @Test
    void protectedEndpointWithExpiredTokenReturns401()
            throws Exception {

        mockMvc.perform(
                get("/test/protected")
                        .header(
                                "Authorization",
                                "Bearer " + EXPIRED_TOKEN
                        )
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    // ---------------------------------------------------------
    // 6. Valid ADMIN token
    // ---------------------------------------------------------

    @Test
    void validAdminTokenAuthenticatesWithAdminAuthority()
            throws Exception {

        when(jwtService.extractRole(VALID_TOKEN))
                .thenReturn(Role.ADMIN.name());

        mockMvc.perform(
                get("/test/protected")
                        .header(
                                "Authorization",
                                "Bearer " + VALID_TOKEN
                        )
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.authenticated").value(true))
        .andExpect(jsonPath("$.principal").value("15"))
        .andExpect(jsonPath("$.authorities[0]")
                .value("ROLE_ADMIN"));
    }

    // ---------------------------------------------------------
    // 7. Valid CLAIMS_OFFICER token
    // ---------------------------------------------------------

    @Test
    void validClaimsOfficerTokenAuthenticatesWithCorrectAuthority()
            throws Exception {

        when(jwtService.extractRole(VALID_TOKEN))
                .thenReturn(Role.CLAIMS_OFFICER.name());

        mockMvc.perform(
                get("/test/protected")
                        .header(
                                "Authorization",
                                "Bearer " + VALID_TOKEN
                        )
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.authenticated").value(true))
        .andExpect(jsonPath("$.principal").value("15"))
        .andExpect(jsonPath("$.authorities[0]")
                .value("ROLE_CLAIMS_OFFICER"));
    }

    // ---------------------------------------------------------
    // 8. Valid CUSTOMER token
    // ---------------------------------------------------------

    @Test
    void validCustomerTokenAuthenticatesWithCustomerAuthority()
            throws Exception {

        when(jwtService.extractRole(VALID_TOKEN))
                .thenReturn(Role.CUSTOMER.name());

        mockMvc.perform(
                get("/test/protected")
                        .header(
                                "Authorization",
                                "Bearer " + VALID_TOKEN
                        )
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.authenticated").value(true))
        .andExpect(jsonPath("$.principal").value("15"))
        .andExpect(jsonPath("$.authorities[0]")
                .value("ROLE_CUSTOMER"));
    }

    // ---------------------------------------------------------
    // Test-only protected endpoint
    // ---------------------------------------------------------

    @RestController
    static class ProtectedTestController {

        @GetMapping("/test/protected")
        public Map<String, Object> protectedEndpoint(
                Authentication authentication) {

            Collection<String> authorities =
                    authentication.getAuthorities()
                            .stream()
                            .map(GrantedAuthority::getAuthority)
                            .toList();

            return Map.of(
                    "authenticated",
                    authentication.isAuthenticated(),
                    "principal",
                    authentication.getPrincipal(),
                    "authorities",
                    authorities
            );
        }
    }
}