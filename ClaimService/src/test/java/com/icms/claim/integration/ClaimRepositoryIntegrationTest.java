package com.icms.claim.integration;

import com.icms.claim.entity.Claim;
import com.icms.claim.enums.ClaimStatus;
import com.icms.claim.repository.ClaimRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@TestPropertySource(properties = {
        "spring.cloud.config.enabled=false",
        "spring.cloud.config.import-check.enabled=false",
        "spring.config.import="
})
class ClaimRepositoryIntegrationTest {

    @Autowired
    private ClaimRepository claimRepository;
    
    @Autowired
    private EntityManager entityManager;

    private Claim claim;

    @BeforeEach
    void setUp() {
        claim = new Claim();
        claim.setClaimNumber("CLM-IT-000001");
        claim.setCustomerId(900001L);
        claim.setPolicyId(800001L);
        claim.setClaimType("MEDICAL");
        claim.setClaimAmount(new BigDecimal("125000.00"));
        claim.setDescription("PostgreSQL repository integration test");
        claim.setIncidentDate(LocalDate.of(2026, 6, 15));
        claim.setStatus(ClaimStatus.SUBMITTED);
    }

    @Test
    void shouldPersistClaimAndGenerateId() {
        Claim saved = claimRepository.saveAndFlush(claim);

        assertNotNull(saved.getId());
        assertTrue(saved.getId() > 0);
    }

    @Test
    void shouldRetrievePersistedClaimById() {
        Claim saved = claimRepository.saveAndFlush(claim);

        Claim retrieved = claimRepository.findById(saved.getId())
                .orElseThrow();

        assertEquals(saved.getId(), retrieved.getId());
        assertEquals("CLM-IT-000001", retrieved.getClaimNumber());
        assertEquals(900001L, retrieved.getCustomerId());
        assertEquals(800001L, retrieved.getPolicyId());
        assertEquals("MEDICAL", retrieved.getClaimType());
        assertEquals(
                0,
                new BigDecimal("125000.00")
                        .compareTo(retrieved.getClaimAmount())
        );
        assertEquals(
                "PostgreSQL repository integration test",
                retrieved.getDescription()
        );
        assertEquals(
                LocalDate.of(2026, 6, 15),
                retrieved.getIncidentDate()
        );
        assertEquals(ClaimStatus.SUBMITTED, retrieved.getStatus());
    }

    @Test
    void shouldPersistLifecycleTimestampsOnCreate() {
        LocalDateTime beforeSave = LocalDateTime.now();

        Claim saved = claimRepository.saveAndFlush(claim);

        LocalDateTime afterSave = LocalDateTime.now();

        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());

        assertFalse(saved.getCreatedAt().isBefore(beforeSave));
        assertFalse(saved.getCreatedAt().isAfter(afterSave));

        assertFalse(saved.getUpdatedAt().isBefore(beforeSave));
        assertFalse(saved.getUpdatedAt().isAfter(afterSave));

        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
    }

    @Test
    void shouldDefaultStatusToSubmittedWhenStatusIsNull() {
        claim.setStatus(null);

        Claim saved = claimRepository.saveAndFlush(claim);

        assertEquals(ClaimStatus.SUBMITTED, saved.getStatus());
    }

    @Test
    void shouldUpdatePersistedClaim() {
        Claim saved = claimRepository.saveAndFlush(claim);

        saved.setClaimAmount(new BigDecimal("150000.00"));
        saved.setDescription("Updated integration test claim");

        claimRepository.saveAndFlush(saved);
        entityManager.clear();
        
        Claim updated = claimRepository.findById(saved.getId())
                .orElseThrow();

        assertEquals(
                0,
                new BigDecimal("150000.00")
                        .compareTo(updated.getClaimAmount())
        );
        assertEquals(
                "Updated integration test claim",
                updated.getDescription()
        );
    }

    @Test
    void shouldRejectDuplicateClaimNumber() {
        claimRepository.saveAndFlush(claim);

        Claim duplicate = new Claim();
        duplicate.setClaimNumber("CLM-IT-000001");
        duplicate.setCustomerId(900002L);
        duplicate.setPolicyId(800002L);
        duplicate.setClaimType("MEDICAL");
        duplicate.setClaimAmount(new BigDecimal("50000.00"));
        duplicate.setDescription("Duplicate claim number test");
        duplicate.setIncidentDate(LocalDate.of(2026, 6, 20));
        duplicate.setStatus(ClaimStatus.SUBMITTED);

        assertThrows(
                DataIntegrityViolationException.class,
                () -> claimRepository.saveAndFlush(duplicate)
        );
    }

    @Test
    void shouldDeletePersistedClaim() {
        Claim saved = claimRepository.saveAndFlush(claim);
        Long id = saved.getId();

        claimRepository.delete(saved);
        claimRepository.flush();

        assertTrue(claimRepository.findById(id).isEmpty());
    }
}