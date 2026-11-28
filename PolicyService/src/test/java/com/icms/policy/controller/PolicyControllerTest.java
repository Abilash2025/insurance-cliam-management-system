package com.icms.policy.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.icms.policy.dto.request.CreatePolicyRequest;
import com.icms.policy.dto.request.UpdatePolicyRequest;
import com.icms.policy.dto.response.PolicyResponse;
import com.icms.policy.enums.PolicyStatus;
import com.icms.policy.service.PolicyService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;


import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.security.test.context.support.WithMockUser;

@WebMvcTest(PolicyController.class)
@ActiveProfiles("test")
@Import(PolicyControllerTest.TestMethodSecurityConfig.class)
class PolicyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PolicyService policyService;

    // ---------------------------------------------------------
    // CREATE POLICY
    // ---------------------------------------------------------

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldCreatePolicySuccessfully() throws Exception {

        CreatePolicyRequest request = new CreatePolicyRequest(
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );

        PolicyResponse response = createPolicyResponse();

        when(policyService.createPolicy(
                any(CreatePolicyRequest.class),
                any()
        )).thenReturn(response);

        mockMvc.perform(
                post("/api/policies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message")
                .value("Policy created successfully"))
        .andExpect(jsonPath("$.data.id").value(1))
        .andExpect(jsonPath("$.data.policyNumber")
                .value("POL-000001"))
        .andExpect(jsonPath("$.data.customerId").value(1))
        .andExpect(jsonPath("$.data.policyType")
                .value("HEALTH"))
        .andExpect(jsonPath("$.data.status")
                .value("WAITING_FOR_ACTIVATION"));

        verify(policyService, times(1))
                .createPolicy(
                        any(CreatePolicyRequest.class),
                        any()
                );
    }

    // ---------------------------------------------------------
    // GET POLICY BY ID
    // ---------------------------------------------------------

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldGetPolicyByIdSuccessfully() throws Exception {

        PolicyResponse response = createPolicyResponse();

        when(policyService.getPolicyById(
                eq(1L),
                any()
        )).thenReturn(response);

        mockMvc.perform(
                get("/api/policies/1")
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message")
                .value("Policy retrieved successfully"))
        .andExpect(jsonPath("$.data.id").value(1))
        .andExpect(jsonPath("$.data.policyNumber")
                .value("POL-000001"))
        .andExpect(jsonPath("$.data.customerId").value(1));

        verify(policyService)
                .getPolicyById(
                        eq(1L),
                        any()
                );
    }

    // ---------------------------------------------------------
    // GET ALL POLICIES
    // ---------------------------------------------------------

    @Test
    @WithMockUser(username = "officer", roles = "CLAIMS_OFFICER")
    void shouldGetAllPoliciesSuccessfully() throws Exception {

        PolicyResponse firstPolicy = createPolicyResponse();

        PolicyResponse secondPolicy = new PolicyResponse(
                2L,
                "POL-000002",
                1L,
                "LIFE",
                new BigDecimal("7000.00"),
                new BigDecimal("1000000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                PolicyStatus.ACTIVE,
                null,
                null
        );

        when(policyService.getAllPolicies())
                .thenReturn(List.of(firstPolicy, secondPolicy));

        mockMvc.perform(
                get("/api/policies")
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message")
                .value("Policies retrieved successfully"))
        .andExpect(jsonPath("$.data.length()").value(2))
        .andExpect(jsonPath("$.data[0].policyNumber")
                .value("POL-000001"))
        .andExpect(jsonPath("$.data[1].policyNumber")
                .value("POL-000002"));

        verify(policyService)
                .getAllPolicies();
    }

    // ---------------------------------------------------------
    // REQUEST POLICY UPDATE
    // ---------------------------------------------------------

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldRequestPolicyUpdateSuccessfully() throws Exception {

        UpdatePolicyRequest request = new UpdatePolicyRequest(
                "LIFE",
                new BigDecimal("7000.00"),
                new BigDecimal("1000000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );

        PolicyResponse response = new PolicyResponse(
                1L,
                "POL-000001",
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                PolicyStatus.UPDATE_REQUESTED,
                null,
                null
        );

        when(policyService.requestPolicyUpdate(
                eq(1L),
                any(UpdatePolicyRequest.class),
                any()
        )).thenReturn(response);

        mockMvc.perform(
                put("/api/policies/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.status")
                .value("UPDATE_REQUESTED"));

        verify(policyService)
                .requestPolicyUpdate(
                        eq(1L),
                        any(UpdatePolicyRequest.class),
                        any()
                );
    }

    // ---------------------------------------------------------
    // APPROVE POLICY UPDATE
    // ---------------------------------------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void shouldApprovePolicyUpdateSuccessfully() throws Exception {

        PolicyResponse response = createActivePolicyResponse();

        when(policyService.approvePolicyUpdate(1L))
                .thenReturn(response);

        mockMvc.perform(
                patch("/api/policies/1/approve-update")
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success")
                .value(true));

        verify(policyService)
                .approvePolicyUpdate(1L);
    }

    // ---------------------------------------------------------
    // ACTIVATE POLICY
    // ---------------------------------------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void shouldActivatePolicySuccessfully() throws Exception {

        PolicyResponse response = createActivePolicyResponse();

        when(policyService.activatePolicy(1L))
                .thenReturn(response);

        mockMvc.perform(
                patch("/api/policies/1/activate")
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success")
                .value(true))
        .andExpect(jsonPath("$.message")
                .value("Policy activated successfully"))
        .andExpect(jsonPath("$.data.status")
                .value("ACTIVE"));

        verify(policyService, times(1))
                .activatePolicy(1L);
    }

    // ---------------------------------------------------------
    // DEACTIVATE POLICY
    // ---------------------------------------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void shouldDeactivatePolicySuccessfully() throws Exception {

        PolicyResponse response = new PolicyResponse(
                1L,
                "POL-000001",
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                PolicyStatus.INACTIVE,
                null,
                null
        );

        when(policyService.deactivatePolicy(1L))
                .thenReturn(response);

        mockMvc.perform(
                patch("/api/policies/1/deactivate")
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status")
                .value("INACTIVE"));

        verify(policyService)
                .deactivatePolicy(1L);
    }

    // ---------------------------------------------------------
    // DELETE POLICY
    // ---------------------------------------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void shouldDeletePolicySuccessfully() throws Exception {

        doNothing()
                .when(policyService)
                .deletePolicy(1L);

        mockMvc.perform(
                delete("/api/policies/1")
        )
        .andExpect(status().isNoContent());

        verify(policyService)
                .deletePolicy(1L);
    }

    // ---------------------------------------------------------
    // RBAC - FORBIDDEN
    // ---------------------------------------------------------

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void customerCannotGetAllPolicies() throws Exception {

        mockMvc.perform(
                get("/api/policies")
        )
        .andExpect(status().isForbidden());

        verify(policyService, never())
                .getAllPolicies();
    }

    @Test
    @WithMockUser(username = "officer", roles = "CLAIMS_OFFICER")
    void claimsOfficerCannotCreatePolicy() throws Exception {

        CreatePolicyRequest request = new CreatePolicyRequest(
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );

        mockMvc.perform(
                post("/api/policies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                objectMapper.writeValueAsString(request)
                        )
        )
        .andExpect(status().isForbidden());

        verify(policyService, never())
                .createPolicy(
                        any(CreatePolicyRequest.class),
                        any()
                );
    }

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void customerCannotApprovePolicyUpdate() throws Exception {

        mockMvc.perform(
                patch("/api/policies/1/approve-update")
        )
        .andExpect(status().isForbidden());

        verify(policyService, never())
                .approvePolicyUpdate(anyLong());
    }

    @Test
    @WithMockUser(username = "officer", roles = "CLAIMS_OFFICER")
    void claimsOfficerCannotDeletePolicy() throws Exception {

        mockMvc.perform(
                delete("/api/policies/1")
        )
        .andExpect(status().isForbidden());

        verify(policyService, never())
                .deletePolicy(anyLong());
    }

    // ---------------------------------------------------------
    // VALIDATION
    // ---------------------------------------------------------

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldReturnBadRequestWhenCreatePolicyRequestIsInvalid()
            throws Exception {

        CreatePolicyRequest request = new CreatePolicyRequest(
                null,
                "",
                null,
                null,
                null,
                null
        );

        mockMvc.perform(
                post("/api/policies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                objectMapper.writeValueAsString(request)
                        )
        )
        .andExpect(status().isBadRequest());

        verifyNoInteractions(policyService);
    }

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldReturnBadRequestWhenUpdatePolicyRequestIsInvalid()
            throws Exception {

        UpdatePolicyRequest request = new UpdatePolicyRequest(
                "",
                null,
                null,
                null,
                null
        );

        mockMvc.perform(
                put("/api/policies/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                objectMapper.writeValueAsString(request)
                        )
        )
        .andExpect(status().isBadRequest());

        verifyNoInteractions(policyService);
    }

    // ---------------------------------------------------------
    // TEST SECURITY CONFIGURATION
    // ---------------------------------------------------------

    @TestConfiguration(proxyBeanMethods = false)
    @EnableMethodSecurity
    static class TestMethodSecurityConfig {
    }

    // ---------------------------------------------------------
    // HELPERS
    // ---------------------------------------------------------

    private PolicyResponse createPolicyResponse() {

        return new PolicyResponse(
                1L,
                "POL-000001",
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                PolicyStatus.WAITING_FOR_ACTIVATION,
                null,
                null
        );
    }

    private PolicyResponse createActivePolicyResponse() {

        return new PolicyResponse(
                1L,
                "POL-000001",
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                PolicyStatus.ACTIVE,
                null,
                null
        );
    }
}