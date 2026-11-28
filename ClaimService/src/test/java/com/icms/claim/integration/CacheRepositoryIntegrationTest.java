
package com.icms.claim.integration;

import com.icms.claim.entity.CustomerCache;
import com.icms.claim.entity.PolicyCache;
import com.icms.claim.repository.CustomerCacheRepository;
import com.icms.claim.repository.PolicyCacheRepository;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.cloud.config.enabled=false",
        "spring.cloud.config.import-check.enabled=false",
        "spring.config.import="
})
class CacheRepositoryIntegrationTest {

    @Autowired
    private CustomerCacheRepository customerCacheRepository;

    @Autowired
    private PolicyCacheRepository policyCacheRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void cleanDatabase() {
        policyCacheRepository.deleteAll();
        customerCacheRepository.deleteAll();
        entityManager.flush();
    }

    @Test
    void shouldPersistAndRetrieveCustomerCache() {
        CustomerCache customer = createCustomer(1001L);

        customerCacheRepository.saveAndFlush(customer);
        entityManager.clear();

        Optional<CustomerCache> result =
                customerCacheRepository.findById(1001L);

        assertThat(result).isPresent();
        assertThat(result.get().getCustomerNumber()).isEqualTo("CUS-1001");
        assertThat(result.get().getFirstName()).isEqualTo("Arun");
        assertThat(result.get().getLastName()).isEqualTo("Kumar");
        assertThat(result.get().getEmail()).isEqualTo("arun@example.com");
        assertThat(result.get().getPhone()).isEqualTo("9876543210");
    }

    @Test
    void shouldUpdatePersistedCustomerCache() {
        customerCacheRepository.saveAndFlush(createCustomer(1002L));

        CustomerCache customer =
                customerCacheRepository.findById(1002L).orElseThrow();

        customer.setEmail("updated@example.com");
        customer.setPhone("9123456780");

        customerCacheRepository.saveAndFlush(customer);
        entityManager.clear();

        CustomerCache updated =
                customerCacheRepository.findById(1002L).orElseThrow();

        assertThat(updated.getEmail()).isEqualTo("updated@example.com");
        assertThat(updated.getPhone()).isEqualTo("9123456780");
        assertThat(updated.getFirstName()).isEqualTo("Arun");
        assertThat(updated.getLastName()).isEqualTo("Kumar");
    }

    @Test
    void shouldDeleteCustomerCache() {
        customerCacheRepository.saveAndFlush(createCustomer(1003L));

        customerCacheRepository.deleteById(1003L);
        customerCacheRepository.flush();

        assertThat(customerCacheRepository.findById(1003L)).isEmpty();
    }

    @Test
    void shouldPersistAndRetrievePolicyCacheWithAllFields() {
        PolicyCache policy = createPolicy(2001L);

        policyCacheRepository.saveAndFlush(policy);
        entityManager.clear();

        PolicyCache result =
                policyCacheRepository.findById(2001L).orElseThrow();

        assertThat(result.getPolicyNumber()).isEqualTo("POL-2001");
        assertThat(result.getCustomerId()).isEqualTo(1001L);
        assertThat(result.getPolicyType()).isEqualTo("HEALTH");
        assertThat(result.getPremiumAmount())
                .isEqualByComparingTo("12500.50");
        assertThat(result.getCoverageAmount())
                .isEqualByComparingTo("500000.00");
        assertThat(result.getStartDate())
                .isEqualTo(LocalDate.of(2026, 1, 1));
        assertThat(result.getEndDate())
                .isEqualTo(LocalDate.of(2026, 12, 31));
        assertThat(result.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void shouldUpdatePersistedPolicyCache() {
        policyCacheRepository.saveAndFlush(createPolicy(2002L));

        PolicyCache policy =
                policyCacheRepository.findById(2002L).orElseThrow();

        policy.setStatus("EXPIRED");
        policy.setCoverageAmount(new BigDecimal("750000.00"));

        policyCacheRepository.saveAndFlush(policy);
        entityManager.clear();

        PolicyCache updated =
                policyCacheRepository.findById(2002L).orElseThrow();

        assertThat(updated.getStatus()).isEqualTo("EXPIRED");
        assertThat(updated.getCoverageAmount())
                .isEqualByComparingTo("750000.00");
        assertThat(updated.getPolicyNumber()).isEqualTo("POL-2002");
        assertThat(updated.getCustomerId()).isEqualTo(1001L);
    }

    @Test
    void shouldDeletePolicyCache() {
        policyCacheRepository.saveAndFlush(createPolicy(2003L));

        policyCacheRepository.deleteById(2003L);
        policyCacheRepository.flush();

        assertThat(policyCacheRepository.findById(2003L)).isEmpty();
    }

    @Test
    void shouldPersistNullableCustomerCacheFields() {
        CustomerCache customer = new CustomerCache();
        customer.setId(1004L);
        customer.setCustomerNumber("CUS-1004");
        customer.setFirstName("Priya");

        customerCacheRepository.saveAndFlush(customer);
        entityManager.clear();

        CustomerCache result =
                customerCacheRepository.findById(1004L).orElseThrow();

        assertThat(result.getCustomerNumber()).isEqualTo("CUS-1004");
        assertThat(result.getFirstName()).isEqualTo("Priya");
        assertThat(result.getLastName()).isNull();
        assertThat(result.getEmail()).isNull();
        assertThat(result.getPhone()).isNull();
    }

    private CustomerCache createCustomer(Long id) {
        CustomerCache customer = new CustomerCache();
        customer.setId(id);
        customer.setCustomerNumber("CUS-" + id);
        customer.setFirstName("Arun");
        customer.setLastName("Kumar");
        customer.setEmail("arun@example.com");
        customer.setPhone("9876543210");
        return customer;
    }

    private PolicyCache createPolicy(Long id) {
        PolicyCache policy = new PolicyCache();
        policy.setId(id);
        policy.setPolicyNumber("POL-" + id);
        policy.setCustomerId(1001L);
        policy.setPolicyType("HEALTH");
        policy.setPremiumAmount(new BigDecimal("12500.50"));
        policy.setCoverageAmount(new BigDecimal("500000.00"));
        policy.setStartDate(LocalDate.of(2026, 1, 1));
        policy.setEndDate(LocalDate.of(2026, 12, 31));
        policy.setStatus("ACTIVE");
        return policy;
    }
}
