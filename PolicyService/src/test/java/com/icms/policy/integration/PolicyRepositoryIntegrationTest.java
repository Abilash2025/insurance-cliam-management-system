package com.icms.policy.integration;

import com.icms.policy.entity.Policy;
import com.icms.policy.enums.PolicyStatus;
import com.icms.policy.repository.PolicyRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
@ActiveProfiles("test")
class PolicyRepositoryIntegrationTest {

    @Autowired
    private PolicyRepository policyRepository;

    @Test
    void shouldPersistAndRetrievePolicy() {
        Policy policy = createPolicy("POL-IT-TEST-001", 900001L);

        Policy savedPolicy = policyRepository.saveAndFlush(policy);

        assertThat(savedPolicy.getId()).isNotNull();
        assertThat(savedPolicy.getCreatedAt()).isNotNull();
        assertThat(savedPolicy.getUpdatedAt()).isNotNull();
        assertThat(savedPolicy.getStatus())
                .isEqualTo(PolicyStatus.WAITING_FOR_ACTIVATION);

        Optional<Policy> retrievedPolicy =
                policyRepository.findById(savedPolicy.getId());

        assertThat(retrievedPolicy).isPresent();
        assertThat(retrievedPolicy.get().getPolicyNumber())
                .isEqualTo("POL-IT-TEST-001");
        assertThat(retrievedPolicy.get().getCustomerId())
                .isEqualTo(900001L);
        assertThat(retrievedPolicy.get().getPremiumAmount())
                .isEqualByComparingTo("5000.00");
        assertThat(retrievedPolicy.get().getCoverageAmount())
                .isEqualByComparingTo("500000.00");
    }

    @Test
    void shouldFindPoliciesByCustomerId() {
        policyRepository.saveAndFlush(
                createPolicy("POL-IT-TEST-002", 900002L));

        policyRepository.saveAndFlush(
                createPolicy("POL-IT-TEST-003", 900002L));

        List<Policy> policies =
                policyRepository.findByCustomerId(900002L);

        assertThat(policies).hasSize(2);
        assertThat(policies)
                .extracting(Policy::getPolicyNumber)
                .containsExactlyInAnyOrder(
                        "POL-IT-TEST-002",
                        "POL-IT-TEST-003"
                );
    }

    @Test
    void shouldCheckWhetherPolicyExistsByPolicyNumber() {
        policyRepository.saveAndFlush(
                createPolicy("POL-IT-TEST-004", 900004L));

        assertThat(
                policyRepository.existsByPolicyNumber("POL-IT-TEST-004")
        ).isTrue();

        assertThat(
                policyRepository.existsByPolicyNumber("POL-IT-MISSING")
        ).isFalse();
    }

    @Test
    void shouldCheckWhetherCustomerHasPolicies() {
        policyRepository.saveAndFlush(
                createPolicy("POL-IT-TEST-005", 900005L));

        assertThat(
                policyRepository.existsByCustomerId(900005L)
        ).isTrue();

        assertThat(
                policyRepository.existsByCustomerId(900006L)
        ).isFalse();
    }
    
    @Test
    void shouldRejectDuplicatePolicyNumber() {
        policyRepository.saveAndFlush(
                createPolicy("POL-IT-DUPLICATE-001", 900010L));

        assertThrows(DataIntegrityViolationException.class, () -> {
            policyRepository.saveAndFlush(
                    createPolicy("POL-IT-DUPLICATE-001", 900011L));
        });
    }
    
    @Test
    void shouldRejectPolicyWithNullCustomerId() {
        Policy policy = createPolicy("POL-IT-NULL-001", 900012L);
        policy.setCustomerId(null);

        assertThrows(DataIntegrityViolationException.class, () -> {
            policyRepository.saveAndFlush(policy);
        });
    }

    private Policy createPolicy(String policyNumber, Long customerId) {
        Policy policy = new Policy();

        policy.setPolicyNumber(policyNumber);
        policy.setCustomerId(customerId);
        policy.setPolicyType("HEALTH");
        policy.setPremiumAmount(new BigDecimal("5000.00"));
        policy.setCoverageAmount(new BigDecimal("500000.00"));
        policy.setStartDate(LocalDate.of(2026, 1, 1));
        policy.setEndDate(LocalDate.of(2027, 1, 1));

        // Deliberately leave status null to test the @PrePersist default.
        return policy;
    }
}