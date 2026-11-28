package com.icms.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.icms.auth.config.SecurityConfig;
import com.icms.auth.dto.CreateUserRequest;
import com.icms.auth.dto.CreateUserResponse;
import com.icms.auth.exception.GlobalExceptionHandler;
import com.icms.auth.security.JwtAuthenticationFilter;
import com.icms.auth.security.JwtService;
import com.icms.auth.service.AuthServiceImpl;

@WebMvcTest(controllers = AdminController.class)
@AutoConfigureMockMvc
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        GlobalExceptionHandler.class
})
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthServiceImpl authService;

    @MockitoBean
    private JwtService jwtService;

    private static final String CREATE_USER_REQUEST = """
            {
                "email": "officer@example.com",
                "password": "Password@123",
                "role": "CLAIMS_OFFICER"
            }
            """;

    @Test
    void adminCanCreateUser() throws Exception {
        when(authService.createUser(any(CreateUserRequest.class)))
                .thenReturn(org.mockito.Mockito.mock(CreateUserResponse.class));

        mockMvc.perform(post("/api/admin/users")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_USER_REQUEST))
                .andExpect(status().isCreated());

        verify(authService).createUser(any(CreateUserRequest.class));
    }

    @Test
    void customerCannotCreateUser() throws Exception {
        mockMvc.perform(post("/api/admin/users")
                        .with(user("customer").roles("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_USER_REQUEST))
                .andExpect(status().isForbidden());

        verifyNoInteractions(authService);
    }

    @Test
    void claimsOfficerCannotCreateUser() throws Exception {
        mockMvc.perform(post("/api/admin/users")
                        .with(user("claims-officer").roles("CLAIMS_OFFICER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_USER_REQUEST))
                .andExpect(status().isForbidden());

        verifyNoInteractions(authService);
    }

    @Test
    void unauthenticatedUserCannotCreateUser() throws Exception {
        mockMvc.perform(post("/api/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_USER_REQUEST))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(authService);
    }
}
