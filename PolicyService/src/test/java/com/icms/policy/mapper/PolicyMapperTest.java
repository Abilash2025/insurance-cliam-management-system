package com.icms.policy.mapper;

import com.icms.policy.dto.request.CreatePolicyRequest;
import com.icms.policy.dto.request.UpdatePolicyRequest;
import com.icms.policy.dto.response.PolicyResponse;
import com.icms.policy.entity.Policy;
import com.icms.policy.enums.PolicyStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PolicyMapperTest {

    private PolicyMapper policyMapper;

    @BeforeEach
    void setUp() {
        policyMapper = new PolicyMapper();
    }

    // ---------------------------------------------------------
    // CREATE REQUEST -> ENTITY
    // ---------------------------------------------------------

    @Test
    void shouldMapCreatePolicyRequestToEntity() {

        CreatePolicyRequest request = new CreatePolicyRequest(
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );

        Policy policy = policyMapper.toEntity(request);

        assertNotNull(policy);

        assertEquals(1L, policy.getCustomerId());
        assertEquals("HEALTH", policy.getPolicyType());
        assertEquals(
                new BigDecimal("5000.00"),
                policy.getPremiumAmount()
        );
        assertEquals(
                new BigDecimal("500000.00"),
                policy.getCoverageAmount()
        );
        assertEquals(
                LocalDate.of(2026, 1, 1),
                policy.getStartDate()
        );
        assertEquals(
                LocalDate.of(2026, 12, 31),
                policy.getEndDate()
        );
    }

    // ---------------------------------------------------------
    // UPDATE REQUEST -> EXISTING ENTITY
    // ---------------------------------------------------------

    @Test
    void shouldUpdatePolicyEntityFromUpdateRequest() {

        Policy policy = new Policy();

        policy.setId(1L);
        policy.setPolicyNumber("POL-000001");
        policy.setCustomerId(1L);
        policy.setPolicyType("HEALTH");
        policy.setPremiumAmount(new BigDecimal("5000.00"));
        policy.setCoverageAmount(new BigDecimal("500000.00"));
        policy.setStartDate(LocalDate.of(2026, 1, 1));
        policy.setEndDate(LocalDate.of(2026, 12, 31));
        policy.setStatus(PolicyStatus.ACTIVE);

        UpdatePolicyRequest request = new UpdatePolicyRequest(
                "LIFE",
                new BigDecimal("7000.00"),
                new BigDecimal("1000000.00"),
                LocalDate.of(2026, 2, 1),
                LocalDate.of(2026, 12, 31)
        );

        policyMapper.updateEntity(policy, request);

        assertEquals("LIFE", policy.getPolicyType());
        assertEquals(
                new BigDecimal("7000.00"),
                policy.getPremiumAmount()
        );
        assertEquals(
                new BigDecimal("1000000.00"),
                policy.getCoverageAmount()
        );
        assertEquals(
                LocalDate.of(2026, 2, 1),
                policy.getStartDate()
        );
        assertEquals(
                LocalDate.of(2026, 12, 31),
                policy.getEndDate()
        );

        // Fields that should NOT be changed by update
        assertEquals(1L, policy.getId());
        assertEquals("POL-000001", policy.getPolicyNumber());
        assertEquals(1L, policy.getCustomerId());
        assertEquals(PolicyStatus.ACTIVE, policy.getStatus());
    }

    // ---------------------------------------------------------
    // ENTITY -> RESPONSE
    // ---------------------------------------------------------

    @Test
    void shouldMapPolicyEntityToResponse() {

        Policy policy = new Policy();

        policy.setId(1L);
        policy.setPolicyNumber("POL-000001");
        policy.setCustomerId(1L);
        policy.setPolicyType("HEALTH");
        policy.setPremiumAmount(new BigDecimal("5000.00"));
        policy.setCoverageAmount(new BigDecimal("500000.00"));
        policy.setStartDate(LocalDate.of(2026, 1, 1));
        policy.setEndDate(LocalDate.of(2026, 12, 31));
        policy.setStatus(PolicyStatus.ACTIVE);

        PolicyResponse response =
                policyMapper.toResponse(policy);

        assertNotNull(response);

        assertEquals(1L, response.id());
        assertEquals("POL-000001", response.policyNumber());
        assertEquals(1L, response.customerId());
        assertEquals("HEALTH", response.policyType());
        assertEquals(
                new BigDecimal("5000.00"),
                response.premiumAmount()
        );
        assertEquals(
                new BigDecimal("500000.00"),
                response.coverageAmount()
        );
        assertEquals(
                LocalDate.of(2026, 1, 1),
                response.startDate()
        );
        assertEquals(
                LocalDate.of(2026, 12, 31),
                response.endDate()
        );
        assertEquals(
                PolicyStatus.ACTIVE,
                response.status()
        );
    }
}