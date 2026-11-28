package com.icms.claim.mapper;

import com.icms.claim.dto.request.CreateClaimRequest;
import com.icms.claim.dto.request.UpdateClaimRequest;
import com.icms.claim.dto.response.ClaimResponse;
import com.icms.claim.entity.Claim;
import com.icms.claim.enums.ClaimStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ClaimMapperTest {

    private ClaimMapper claimMapper;

    @BeforeEach
    void setUp() {
        claimMapper = new ClaimMapper();
    }

    @Test
    void shouldMapCreateRequestToEntity() {

        CreateClaimRequest request = new CreateClaimRequest(
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15)
        );

        Claim claim = claimMapper.toEntity(request);

        assertNotNull(claim);

        assertEquals(
                1L,
                claim.getCustomerId()
        );

        assertEquals(
                10L,
                claim.getPolicyId()
        );

        assertEquals(
                "MEDICAL",
                claim.getClaimType()
        );

        assertEquals(
                new BigDecimal("100000"),
                claim.getClaimAmount()
        );

        assertEquals(
                "Hospitalization",
                claim.getDescription()
        );

        assertEquals(
                LocalDate.of(2026, 6, 15),
                claim.getIncidentDate()
        );
    }


    @Test
    void shouldMapUpdateRequestToEntity() {

        Claim claim = new Claim();

        claim.setClaimType("ACCIDENT");
        claim.setClaimAmount(
                new BigDecimal("50000")
        );
        claim.setDescription("Old description");
        claim.setIncidentDate(
                LocalDate.of(2026, 5, 10)
        );

        UpdateClaimRequest request = new UpdateClaimRequest(
                "MEDICAL",
                new BigDecimal("120000"),
                "Updated description",
                LocalDate.of(2026, 6, 15)
        );

        claimMapper.updateEntity(
                claim,
                request
        );

        assertEquals(
                "MEDICAL",
                claim.getClaimType()
        );

        assertEquals(
                new BigDecimal("120000"),
                claim.getClaimAmount()
        );

        assertEquals(
                "Updated description",
                claim.getDescription()
        );

        assertEquals(
                LocalDate.of(2026, 6, 15),
                claim.getIncidentDate()
        );
    }


    @Test
    void shouldMapEntityToResponse() {

        LocalDateTime createdAt =
                LocalDateTime.of(
                        2026,
                        6,
                        1,
                        10,
                        30
                );

        LocalDateTime updatedAt =
                LocalDateTime.of(
                        2026,
                        6,
                        2,
                        11,
                        45
                );

        Claim claim = new Claim();

        claim.setId(100L);
        claim.setClaimNumber("CLM-000001");
        claim.setCustomerId(1L);
        claim.setPolicyId(10L);
        claim.setClaimType("MEDICAL");
        claim.setClaimAmount(
                new BigDecimal("100000")
        );
        claim.setDescription("Hospitalization");
        claim.setIncidentDate(
                LocalDate.of(2026, 6, 15)
        );
        claim.setStatus(
                ClaimStatus.SUBMITTED
        );
        claim.setCreatedAt(createdAt);
        claim.setUpdatedAt(updatedAt);

        ClaimResponse response =
                claimMapper.toResponse(claim);

        assertNotNull(response);

        assertEquals(
                100L,
                response.id()
        );

        assertEquals(
                "CLM-000001",
                response.claimNumber()
        );

        assertEquals(
                1L,
                response.customerId()
        );

        assertEquals(
                10L,
                response.policyId()
        );

        assertEquals(
                "MEDICAL",
                response.claimType()
        );

        assertEquals(
                new BigDecimal("100000"),
                response.claimAmount()
        );

        assertEquals(
                "Hospitalization",
                response.description()
        );

        assertEquals(
                LocalDate.of(2026, 6, 15),
                response.incidentDate()
        );

        assertEquals(
                ClaimStatus.SUBMITTED,
                response.status()
        );

        assertEquals(
                createdAt,
                response.createdAt()
        );

        assertEquals(
                updatedAt,
                response.updatedAt()
        );
    }
    
    @Test
    void shouldPreserveUnrelatedFieldsWhenUpdatingEntity() {

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 6, 1, 10, 30);

        LocalDateTime updatedAt =
                LocalDateTime.of(2026, 6, 2, 11, 45);

        Claim claim = new Claim();

        claim.setId(100L);
        claim.setClaimNumber("CLM-000001");
        claim.setCustomerId(1L);
        claim.setPolicyId(10L);
        claim.setClaimType("ACCIDENT");
        claim.setClaimAmount(new BigDecimal("50000"));
        claim.setDescription("Original description");
        claim.setIncidentDate(LocalDate.of(2026, 5, 10));
        claim.setStatus(ClaimStatus.SUBMITTED);
        claim.setCreatedAt(createdAt);
        claim.setUpdatedAt(updatedAt);

        UpdateClaimRequest request = new UpdateClaimRequest(
                "MEDICAL",
                new BigDecimal("120000"),
                "Updated description",
                LocalDate.of(2026, 6, 15)
        );

        claimMapper.updateEntity(claim, request);

        // Fields intended to be updated
        assertEquals("MEDICAL", claim.getClaimType());
        assertEquals(
                new BigDecimal("120000"),
                claim.getClaimAmount()
        );
        assertEquals("Updated description", claim.getDescription());
        assertEquals(
                LocalDate.of(2026, 6, 15),
                claim.getIncidentDate()
        );

        // Unrelated fields must remain unchanged
        assertEquals(100L, claim.getId());
        assertEquals("CLM-000001", claim.getClaimNumber());
        assertEquals(1L, claim.getCustomerId());
        assertEquals(10L, claim.getPolicyId());
        assertEquals(ClaimStatus.SUBMITTED, claim.getStatus());
        assertEquals(createdAt, claim.getCreatedAt());
        assertEquals(updatedAt, claim.getUpdatedAt());
    }   
    
}