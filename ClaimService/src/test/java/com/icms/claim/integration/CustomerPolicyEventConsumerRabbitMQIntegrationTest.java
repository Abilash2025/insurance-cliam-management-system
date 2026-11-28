package com.icms.claim.integration;

import com.icms.claim.config.RabbitMQConfig;
import com.icms.claim.entity.CustomerCache;
import com.icms.claim.entity.PolicyCache;
import com.icms.claim.event.CustomerCreatedEvent;
import com.icms.claim.event.CustomerStatusChangedEvent;
import com.icms.claim.event.CustomerUpdatedEvent;
import com.icms.claim.event.PolicyCreatedEvent;
import com.icms.claim.event.PolicyStatusChangedEvent;
import com.icms.claim.event.PolicyUpdatedEvent;
import com.icms.claim.repository.CustomerCacheRepository;
import com.icms.claim.repository.PolicyCacheRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Duration;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class CustomerPolicyEventConsumerRabbitMQIntegrationTest {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private CustomerCacheRepository customerCacheRepository;

    @Autowired
    private PolicyCacheRepository policyCacheRepository;

    @BeforeEach
    void cleanDatabase() {
        policyCacheRepository.deleteAll();
        customerCacheRepository.deleteAll();
    }

    @Test
    void shouldConsumeCustomerCreatedEventAndPersistCache() {
        CustomerCreatedEvent event = new CustomerCreatedEvent();
        event.setEventId(UUID.randomUUID());
        event.setEventType("CUSTOMER_CREATED");
        event.setSource("customer-service");
        event.setCustomerId(81001L);
        event.setCustomerNumber("CUS-81001");
        event.setFirstName("Arun");
        event.setLastName("Kumar");
        event.setEmail("arun81001@example.com");
        event.setPhone("9876543210");
        event.setAddress("Chennai");

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.CUSTOMER_EXCHANGE,
                RabbitMQConfig.CUSTOMER_CREATED_ROUTING_KEY,
                event
        );

        awaitCondition(() -> customerCacheRepository
                .findById(81001L)
                .map(customer -> "CUS-81001".equals(
                        customer.getCustomerNumber()))
                .orElse(false));

        CustomerCache saved =
                customerCacheRepository.findById(81001L).orElseThrow();

        assertThat(saved.getFirstName()).isEqualTo("Arun");
        assertThat(saved.getLastName()).isEqualTo("Kumar");
        assertThat(saved.getEmail()).isEqualTo("arun81001@example.com");
        assertThat(saved.getPhone()).isEqualTo("9876543210");
    }

    @Test
    void shouldConsumeCustomerUpdatedEventAndUpdateExistingCache() {
        CustomerCache customer = new CustomerCache();
        customer.setId(81002L);
        customer.setCustomerNumber("CUS-81002");
        customer.setFirstName("Old");
        customer.setLastName("Name");
        customer.setEmail("old@example.com");
        customer.setPhone("9000000000");
        customerCacheRepository.saveAndFlush(customer);

        CustomerUpdatedEvent event = new CustomerUpdatedEvent();
        event.setEventId(UUID.randomUUID());
        event.setEventType("CUSTOMER_UPDATED");
        event.setSource("customer-service");
        event.setCustomerId(81002L);
        event.setCustomerNumber("CUS-81002");
        event.setFirstName("New");
        event.setLastName("Name");
        event.setEmail("new@example.com");
        event.setPhone("9111111111");
        event.setAddress("Chennai");

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.CUSTOMER_EXCHANGE,
                RabbitMQConfig.CUSTOMER_UPDATED_ROUTING_KEY,
                event
        );

        awaitCondition(() -> customerCacheRepository
                .findById(81002L)
                .map(saved -> "new@example.com".equals(saved.getEmail()))
                .orElse(false));

        CustomerCache updated =
                customerCacheRepository.findById(81002L).orElseThrow();

        assertThat(updated.getFirstName()).isEqualTo("New");
        assertThat(updated.getEmail()).isEqualTo("new@example.com");
        assertThat(updated.getPhone()).isEqualTo("9111111111");
    }

    @Test
    void shouldCreateCustomerCacheWhenUpdateEventArrivesFirst() {
        CustomerUpdatedEvent event = new CustomerUpdatedEvent();
        event.setEventId(UUID.randomUUID());
        event.setEventType("CUSTOMER_UPDATED");
        event.setSource("customer-service");
        event.setCustomerId(81003L);
        event.setCustomerNumber("CUS-81003");
        event.setFirstName("Priya");
        event.setLastName("Ravi");
        event.setEmail("priya81003@example.com");
        event.setPhone("9222222222");

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.CUSTOMER_EXCHANGE,
                RabbitMQConfig.CUSTOMER_UPDATED_ROUTING_KEY,
                event
        );

        awaitCondition(() -> customerCacheRepository
                .findById(81003L)
                .isPresent());

        CustomerCache saved =
                customerCacheRepository.findById(81003L).orElseThrow();

        assertThat(saved.getFirstName()).isEqualTo("Priya");
        assertThat(saved.getEmail()).isEqualTo("priya81003@example.com");
    }

    @Test
    void shouldConsumeCustomerStatusEventWithoutChangingCustomerCache() {
        CustomerCache customer = new CustomerCache();
        customer.setId(81004L);
        customer.setCustomerNumber("CUS-81004");
        customer.setFirstName("Test");
        customer.setLastName("Customer");
        customer.setEmail("before@example.com");
        customer.setPhone("9333333333");
        customerCacheRepository.saveAndFlush(customer);

        CustomerStatusChangedEvent event =
                new CustomerStatusChangedEvent();

        event.setEventId(UUID.randomUUID());
        event.setEventType("CUSTOMER_STATUS_CHANGED");
        event.setSource("customer-service");
        event.setCustomerId(81004L);
        event.setCustomerNumber("CUS-81004");
        event.setEmail("before@example.com");
        event.setOldStatus("ACTIVE");
        event.setNewStatus("INACTIVE");

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.CUSTOMER_EXCHANGE,
                RabbitMQConfig.CUSTOMER_STATUS_ROUTING_KEY,
                event
        );

        // The listener intentionally makes no cache changes.
        // Wait for the queue to be consumed before checking persistence.
        awaitCondition(() -> rabbitTemplate.execute(channel ->
                channel.messageCount("claim.customer.status.queue")) == 0L);

        CustomerCache unchanged =
                customerCacheRepository.findById(81004L).orElseThrow();

        assertThat(unchanged.getEmail()).isEqualTo("before@example.com");
        assertThat(unchanged.getFirstName()).isEqualTo("Test");
    }

    @Test
    void shouldConsumePolicyCreatedEventAndPersistCache() {
        PolicyCreatedEvent event = createPolicyCreatedEvent(82001L);

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.POLICY_EXCHANGE,
                RabbitMQConfig.POLICY_CREATED_ROUTING_KEY,
                event
        );

        awaitCondition(() -> policyCacheRepository
                .findById(82001L)
                .isPresent());

        PolicyCache saved =
                policyCacheRepository.findById(82001L).orElseThrow();

        assertThat(saved.getPolicyNumber()).isEqualTo("POL-82001");
        assertThat(saved.getCustomerId()).isEqualTo(81001L);
        assertThat(saved.getPolicyType()).isEqualTo("HEALTH");
        assertThat(saved.getPremiumAmount())
                .isEqualByComparingTo("12500.50");
        assertThat(saved.getCoverageAmount())
                .isEqualByComparingTo("500000.00");
        assertThat(saved.getStartDate())
                .isEqualTo(LocalDate.of(2026, 1, 1));
        assertThat(saved.getEndDate())
                .isEqualTo(LocalDate.of(2026, 12, 31));
        assertThat(saved.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void shouldConsumePolicyUpdatedEventAndUpdateExistingCache() {
        PolicyCache existing = createPolicyCache(82002L);
        existing.setPolicyNumber("POL-OLD");
        policyCacheRepository.saveAndFlush(existing);

        PolicyUpdatedEvent event = createPolicyUpdatedEvent(82002L);
        event.setPolicyNumber("POL-82002");
        event.setCoverageAmount(new BigDecimal("750000.00"));
        event.setStatus("RENEWED");

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.POLICY_EXCHANGE,
                RabbitMQConfig.POLICY_UPDATED_ROUTING_KEY,
                event
        );

        awaitCondition(() -> policyCacheRepository
                .findById(82002L)
                .map(saved -> "POL-82002".equals(saved.getPolicyNumber()))
                .orElse(false));

        PolicyCache updated =
                policyCacheRepository.findById(82002L).orElseThrow();

        assertThat(updated.getCoverageAmount())
                .isEqualByComparingTo("750000.00");
        assertThat(updated.getStatus()).isEqualTo("RENEWED");
    }

    @Test
    void shouldCreatePolicyCacheWhenUpdateEventArrivesFirst() {
        PolicyUpdatedEvent event = createPolicyUpdatedEvent(82003L);

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.POLICY_EXCHANGE,
                RabbitMQConfig.POLICY_UPDATED_ROUTING_KEY,
                event
        );

        awaitCondition(() -> policyCacheRepository
                .findById(82003L)
                .isPresent());

        PolicyCache saved =
                policyCacheRepository.findById(82003L).orElseThrow();

        assertThat(saved.getPolicyNumber()).isEqualTo("POL-82003");
        assertThat(saved.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void shouldConsumePolicyStatusEventAndUpdateExistingPolicy() {
        PolicyCache existing = createPolicyCache(82004L);
        existing.setStatus("ACTIVE");
        policyCacheRepository.saveAndFlush(existing);

        PolicyStatusChangedEvent event =
                new PolicyStatusChangedEvent();

        event.setEventId(UUID.randomUUID());
        event.setEventType("POLICY_STATUS_CHANGED");
        event.setSource("policy-service");
        event.setPolicyId(82004L);
        event.setPolicyNumber("POL-82004");
        event.setCustomerId(81001L);
        event.setCustomerNumber("CUS-81001");
        event.setCustomerName("Arun Kumar");
        event.setCustomerEmail("arun@example.com");
        event.setPolicyType("HEALTH");
        event.setOldStatus("ACTIVE");
        event.setNewStatus("EXPIRED");

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.POLICY_EXCHANGE,
                RabbitMQConfig.POLICY_STATUS_ROUTING_KEY,
                event
        );

        awaitCondition(() -> policyCacheRepository
                .findById(82004L)
                .map(saved -> "EXPIRED".equals(saved.getStatus()))
                .orElse(false));

        PolicyCache updated =
                policyCacheRepository.findById(82004L).orElseThrow();

        assertThat(updated.getStatus()).isEqualTo("EXPIRED");
        assertThat(updated.getPolicyNumber()).isEqualTo("POL-82004");
    }

    @Test
    void shouldLeaveCacheUnchangedWhenPolicyStatusEventHasNoMatchingPolicy() {
        PolicyStatusChangedEvent event =
                new PolicyStatusChangedEvent();

        event.setEventId(UUID.randomUUID());
        event.setEventType("POLICY_STATUS_CHANGED");
        event.setSource("policy-service");
        event.setPolicyId(82999L);
        event.setOldStatus("ACTIVE");
        event.setNewStatus("EXPIRED");

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.POLICY_EXCHANGE,
                RabbitMQConfig.POLICY_STATUS_ROUTING_KEY,
                event
        );

        awaitCondition(() -> rabbitTemplate.execute(channel ->
                channel.messageCount("claim.policy.status.queue")) == 0L);

        assertThat(policyCacheRepository.findById(82999L)).isEmpty();
    }

    private PolicyCreatedEvent createPolicyCreatedEvent(Long id) {
        PolicyCreatedEvent event = new PolicyCreatedEvent();
        event.setEventId(UUID.randomUUID());
        event.setEventType("POLICY_CREATED");
        event.setSource("policy-service");
        event.setPolicyId(id);
        event.setPolicyNumber("POL-" + id);
        event.setCustomerId(81001L);
        event.setCustomerNumber("CUS-81001");
        event.setCustomerName("Arun Kumar");
        event.setCustomerEmail("arun@example.com");
        event.setPolicyType("HEALTH");
        event.setPremiumAmount(new BigDecimal("12500.50"));
        event.setCoverageAmount(new BigDecimal("500000.00"));
        event.setStartDate(LocalDate.of(2026, 1, 1));
        event.setEndDate(LocalDate.of(2026, 12, 31));
        event.setStatus("ACTIVE");
        return event;
    }

    private PolicyUpdatedEvent createPolicyUpdatedEvent(Long id) {
        PolicyUpdatedEvent event = new PolicyUpdatedEvent();
        event.setEventId(UUID.randomUUID());
        event.setEventType("POLICY_UPDATED");
        event.setSource("policy-service");
        event.setPolicyId(id);
        event.setPolicyNumber("POL-" + id);
        event.setCustomerId(81001L);
        event.setCustomerNumber("CUS-81001");
        event.setCustomerName("Arun Kumar");
        event.setCustomerEmail("arun@example.com");
        event.setPolicyType("HEALTH");
        event.setPremiumAmount(new BigDecimal("12500.50"));
        event.setCoverageAmount(new BigDecimal("500000.00"));
        event.setStartDate(LocalDate.of(2026, 1, 1));
        event.setEndDate(LocalDate.of(2026, 12, 31));
        event.setStatus("ACTIVE");
        return event;
    }

    private PolicyCache createPolicyCache(Long id) {
        PolicyCache policy = new PolicyCache();
        policy.setId(id);
        policy.setPolicyNumber("POL-" + id);
        policy.setCustomerId(81001L);
        policy.setPolicyType("HEALTH");
        policy.setPremiumAmount(new BigDecimal("12500.50"));
        policy.setCoverageAmount(new BigDecimal("500000.00"));
        policy.setStartDate(LocalDate.of(2026, 1, 1));
        policy.setEndDate(LocalDate.of(2026, 12, 31));
        policy.setStatus("ACTIVE");
        return policy;
    }

    private void awaitCondition(BooleanSupplier condition) {
        long timeoutMillis = Duration.ofSeconds(10).toMillis();
        long pollIntervalMillis = 100;
        long start = System.currentTimeMillis();

        while (System.currentTimeMillis() - start < timeoutMillis) {
            if (condition.getAsBoolean()) {
                return;
            }

            try {
                Thread.sleep(pollIntervalMillis);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new AssertionError(
                        "Interrupted while waiting for RabbitMQ event consumption",
                        exception
                );
            }
        }

        assertThat(condition.getAsBoolean())
                .as("Expected RabbitMQ listener to process the message within 10 seconds")
                .isTrue();
    }
}
