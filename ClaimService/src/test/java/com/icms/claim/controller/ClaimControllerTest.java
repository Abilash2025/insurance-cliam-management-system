package com.icms.claim.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.icms.claim.dto.request.CreateClaimRequest;
import com.icms.claim.dto.request.UpdateClaimRequest;
import com.icms.claim.dto.response.ClaimResponse;
import com.icms.claim.enums.ClaimStatus;
import com.icms.claim.exception.ClaimNotFoundException;
import com.icms.claim.service.ClaimService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ClaimController.class)
@ActiveProfiles("test")
class ClaimControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ClaimService claimService;


    // ============================================================
    // HELPER
    // ============================================================

    private Authentication authentication(
            String username,
            String role) {

        return new UsernamePasswordAuthenticationToken(
                username,
                null,
                List.of(
                        new SimpleGrantedAuthority(
                                "ROLE_" + role
                        )
                )
        );
    }


    // ============================================================
    // CREATE
    // ============================================================

    @Test
    void shouldCreateClaim() throws Exception {

        CreateClaimRequest request = new CreateClaimRequest(
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15)
        );

        ClaimResponse response = new ClaimResponse(
                100L,
                "CLM-000001",
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15),
                ClaimStatus.SUBMITTED,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        Authentication authentication =
                authentication("customer", "CUSTOMER");

        when(claimService.createClaim(
                any(CreateClaimRequest.class),
                any(Authentication.class)
        )).thenReturn(response);

        mockMvc.perform(
                        post("/api/claims")
                        .principal(authentication)
                                .with(
                                        user("customer")
                                                .roles("CUSTOMER")
                                )
                                .contentType(APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.message")
                        .value("Claim created successfully"))
                .andExpect(jsonPath("$.data.id")
                        .value(100))
                .andExpect(jsonPath("$.data.claimNumber")
                        .value("CLM-000001"))
                .andExpect(jsonPath("$.data.customerId")
                        .value(1))
                .andExpect(jsonPath("$.data.policyId")
                        .value(10))
                .andExpect(jsonPath("$.data.status")
                        .value("SUBMITTED"));

        verify(claimService)
                .createClaim(
                        any(CreateClaimRequest.class),
                        any(Authentication.class)
                );
    }


    // ============================================================
    // CREATE VALIDATION
    // ============================================================

    @Test
    void shouldRejectInvalidCreateRequest() throws Exception {

        CreateClaimRequest request = new CreateClaimRequest(
                null,
                null,
                "",
                new BigDecimal("0"),
                "",
                null
        );

        mockMvc.perform(
                        post("/api/claims")
                                .with(
                                        user("customer")
                                                .roles("CUSTOMER")
                                )
                                .contentType(APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(claimService);
    }


    // ============================================================
    // GET BY ID
    // ============================================================

    @Test
    void shouldGetClaimById() throws Exception {

        ClaimResponse response = new ClaimResponse(
                100L,
                "CLM-000001",
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15),
                ClaimStatus.SUBMITTED,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        Authentication authentication =
                authentication("customer", "CUSTOMER");

        when(claimService.getClaimById(
                eq(100L),
                any(Authentication.class)
        )).thenReturn(response);

        mockMvc.perform(
                        get("/api/claims/100")
                                .principal(authentication)
                                .with(
                                        user("customer")
                                                .roles("CUSTOMER")
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.id")
                        .value(100))
                .andExpect(jsonPath("$.data.claimNumber")
                        .value("CLM-000001"));

        verify(claimService)
                .getClaimById(
                        eq(100L),
                        any(Authentication.class)
                );
    }


    // ============================================================
    // GET ALL
    // ============================================================

    @Test
    void shouldGetAllClaims() throws Exception {

        ClaimResponse response = new ClaimResponse(
                100L,
                "CLM-000001",
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15),
                ClaimStatus.SUBMITTED,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(claimService.getAllClaims())
                .thenReturn(List.of(response));

        mockMvc.perform(
                        get("/api/claims")
                                .with(
                                        user("claimsOfficer")
                                                .roles("CLAIMS_OFFICER")
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.length()")
                        .value(1))
                .andExpect(jsonPath("$.data[0].claimNumber")
                        .value("CLM-000001"));

        verify(claimService)
                .getAllClaims();
    }
    
    @Test
    void shouldReturnEmptyListWhenNoClaimsExist() throws Exception {
        when(claimService.getAllClaims())
                .thenReturn(List.of());

        mockMvc.perform(
                        get("/api/claims")
                                .with(user("claimsOfficer").roles("CLAIMS_OFFICER"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(0));

        verify(claimService).getAllClaims();
    }

    // ============================================================
    // UPDATE
    // ============================================================

    @Test
    void shouldUpdateClaim() throws Exception {

        UpdateClaimRequest request = new UpdateClaimRequest(
                "MEDICAL",
                new BigDecimal("120000"),
                "Updated hospitalization details",
                LocalDate.of(2026, 6, 20)
        );

        ClaimResponse response = new ClaimResponse(
                100L,
                "CLM-000001",
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("120000"),
                "Updated hospitalization details",
                LocalDate.of(2026, 6, 20),
                ClaimStatus.SUBMITTED,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        Authentication authentication =
                authentication("customer", "CUSTOMER");

        when(claimService.updateClaim(
                eq(100L),
                any(UpdateClaimRequest.class),
                any(Authentication.class)
        )).thenReturn(response);

        mockMvc.perform(
                        patch("/api/claims/100")
                                .principal(authentication)
                                .with(
                                        user("customer")
                                                .roles("CUSTOMER")
                                )
                                .contentType(APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.id")
                        .value(100))
                .andExpect(jsonPath("$.data.claimAmount")
                        .value(120000));

        verify(claimService)
                .updateClaim(
                        eq(100L),
                        any(UpdateClaimRequest.class),
                        any(Authentication.class)
                );
    }

    @Test
    void shouldRejectInvalidUpdateRequest() throws Exception {
        UpdateClaimRequest request = new UpdateClaimRequest(
                "",
                new BigDecimal("0"),
                "",
                null
        );

        mockMvc.perform(
                        patch("/api/claims/100")
                                .with(user("customer").roles("CUSTOMER"))
                                .contentType(APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(claimService);
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingNonexistentClaim() throws Exception {
        UpdateClaimRequest request = new UpdateClaimRequest(
                "MEDICAL",
                new BigDecimal("120000"),
                "Updated claim details",
                LocalDate.of(2026, 6, 20)
        );

        Authentication authentication =
                authentication("customer", "CUSTOMER");

        when(claimService.updateClaim(
                eq(999L),
                any(UpdateClaimRequest.class),
                any(Authentication.class)
        )).thenThrow(new ClaimNotFoundException("Claim not found: 999"));

        mockMvc.perform(
                        patch("/api/claims/999")
                                .principal(authentication)
                                .with(user("customer").roles("CUSTOMER"))
                                .contentType(APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Claim not found: 999"));

        verify(claimService).updateClaim(
                eq(999L),
                any(UpdateClaimRequest.class),
                any(Authentication.class)
        );
    }
    // ============================================================
    // SUBMIT FOR REVIEW
    // ============================================================

    @Test
    void shouldSubmitClaimForReview() throws Exception {

        ClaimResponse response = new ClaimResponse(
                100L,
                "CLM-000001",
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15),
                ClaimStatus.UNDER_REVIEW,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        Authentication authentication =
                authentication("customer", "CUSTOMER");

        when(claimService.submitForReview(
                eq(100L),
                any(Authentication.class)
        )).thenReturn(response);

        mockMvc.perform(
                        patch("/api/claims/100/submit")
                                .principal(authentication)
                                .with(
                                        user("customer")
                                                .roles("CUSTOMER")
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.status")
                        .value("UNDER_REVIEW"));

        verify(claimService)
                .submitForReview(
                        eq(100L),
                        any(Authentication.class)
                );
    }

    @Test
    void shouldReturnNotFoundWhenSubmittingNonexistentClaim() throws Exception {
        Authentication authentication =
                authentication("customer", "CUSTOMER");

        when(claimService.submitForReview(
                eq(999L),
                any(Authentication.class)
        )).thenThrow(new ClaimNotFoundException("Claim not found: 999"));

        mockMvc.perform(
                        patch("/api/claims/999/submit")
                                .principal(authentication)
                                .with(user("customer").roles("CUSTOMER"))
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Claim not found: 999"));

        verify(claimService).submitForReview(
                eq(999L),
                any(Authentication.class)
        );
    }

    // ============================================================
    // APPROVE
    // ============================================================

    @Test
    void shouldApproveClaim() throws Exception {

        ClaimResponse response = new ClaimResponse(
                100L,
                "CLM-000001",
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15),
                ClaimStatus.APPROVED,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(claimService.approveClaim(100L))
                .thenReturn(response);

        mockMvc.perform(
                        patch("/api/claims/100/approve")
                                .with(
                                        user("claimsOfficer")
                                                .roles("CLAIMS_OFFICER")
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.status")
                        .value("APPROVED"));

        verify(claimService)
                .approveClaim(100L);
    }


    @Test
    void shouldReturnNotFoundWhenApprovingNonexistentClaim() throws Exception {
        when(claimService.approveClaim(999L))
                .thenThrow(new ClaimNotFoundException("Claim not found: 999"));

        mockMvc.perform(
                        patch("/api/claims/999/approve")
                                .with(user("claimsOfficer").roles("CLAIMS_OFFICER"))
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Claim not found: 999"));

        verify(claimService).approveClaim(999L);
    }
    // ============================================================
    // REJECT
    // ============================================================

    @Test
    void shouldRejectClaim() throws Exception {

        ClaimResponse response = new ClaimResponse(
                100L,
                "CLM-000001",
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15),
                ClaimStatus.REJECTED,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(claimService.rejectClaim(100L))
                .thenReturn(response);

        mockMvc.perform(
                        patch("/api/claims/100/reject")
                                .with(
                                        user("claimsOfficer")
                                                .roles("CLAIMS_OFFICER")
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.status")
                        .value("REJECTED"));

        verify(claimService)
                .rejectClaim(100L);
    }
    
    @Test
    void shouldReturnNotFoundWhenRejectingNonexistentClaim() throws Exception {
        when(claimService.rejectClaim(999L))
                .thenThrow(new ClaimNotFoundException("Claim not found: 999"));

        mockMvc.perform(
                        patch("/api/claims/999/reject")
                                .with(user("claimsOfficer").roles("CLAIMS_OFFICER"))
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Claim not found: 999"));

        verify(claimService).rejectClaim(999L);
    }


    // ============================================================
    // DELETE
    // ============================================================

    @Test
    void shouldDeleteClaim() throws Exception {

        Authentication authentication =
                authentication("admin", "ADMIN");

        doNothing()
                .when(claimService)
                .deleteClaim(
                        eq(100L),
                        any(Authentication.class)
                );

        mockMvc.perform(
                        delete("/api/claims/100")
                                .principal(authentication)
                                .with(
                                        user("admin")
                                                .roles("ADMIN")
                                )
                )
                .andExpect(status().isNoContent());

        verify(claimService)
                .deleteClaim(
                        eq(100L),
                        any(Authentication.class)
                );
    }


    // ============================================================
    // NOT FOUND
    // ============================================================

    @Test
    void shouldReturnNotFoundWhenClaimDoesNotExist()
            throws Exception {

        Authentication authentication =
                authentication("customer", "CUSTOMER");

        when(claimService.getClaimById(
                eq(999L),
                any(Authentication.class)
        )).thenThrow(
                new ClaimNotFoundException(
                        "Claim not found: 999"
                )
        );

        mockMvc.perform(
                        get("/api/claims/999")
                                .principal(authentication)
                                .with(
                                        user("customer")
                                                .roles("CUSTOMER")
                                )
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Claim not found: 999"));

        verify(claimService)
                .getClaimById(
                        eq(999L),
                        any(Authentication.class)
                );
    }
}