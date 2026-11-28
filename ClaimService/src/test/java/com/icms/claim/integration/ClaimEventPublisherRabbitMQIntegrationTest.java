package com.icms.claim.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.icms.claim.entity.Claim;
import com.icms.claim.entity.CustomerCache;
import com.icms.claim.entity.PolicyCache;
import com.icms.claim.enums.ClaimStatus;
import com.icms.claim.event.ClaimCreatedEvent;
import com.icms.claim.event.ClaimEventPublisher;
import com.icms.claim.event.ClaimStatusChangedEvent;
import com.icms.claim.event.ClaimUpdatedEvent;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ClaimEventPublisherRabbitMQIntegrationTest {

    private static final String EXCHANGE = "claim.exchange";

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RabbitAdmin rabbitAdmin;

    @Autowired
    private ClaimEventPublisher claimEventPublisher;

    @Autowired
    private ObjectMapper objectMapper;

    private String testQueueName;

    private Claim claim;
    private CustomerCache customer;
    private PolicyCache policy;

    @BeforeEach
    void setUp() {
        testQueueName = "test.claim.events." + UUID.randomUUID();

        TopicExchange exchange =
                new TopicExchange(EXCHANGE, true, false);

        Queue queue =
                new Queue(testQueueName, false, true, true);

        rabbitAdmin.declareExchange(exchange);
        rabbitAdmin.declareQueue(queue);

        rabbitAdmin.declareBinding(
                BindingBuilder.bind(queue)
                        .to(exchange)
                        .with("claim.created")
        );

        rabbitAdmin.declareBinding(
                BindingBuilder.bind(queue)
                        .to(exchange)
                        .with("claim.updated")
        );

        rabbitAdmin.declareBinding(
                BindingBuilder.bind(queue)
                        .to(exchange)
                        .with("claim.status")
        );

        claim = new Claim();
        claim.setId(100L);
        claim.setClaimNumber("CLM-000001");
        claim.setCustomerId(1L);
        claim.setPolicyId(10L);
        claim.setClaimType("MEDICAL");
        claim.setClaimAmount(new BigDecimal("100000.00"));
        claim.setDescription("Hospitalization");
        claim.setIncidentDate(LocalDate.of(2026, 6, 15));
        claim.setStatus(ClaimStatus.SUBMITTED);

        customer = new CustomerCache();
        customer.setId(1L);
        customer.setCustomerNumber("CUS-000001");
        customer.setFirstName("John");
        customer.setLastName("Doe");
        customer.setEmail("john@example.com");
        customer.setPhone("9876543210");

        policy = new PolicyCache();
        policy.setId(10L);
        policy.setPolicyNumber("POL-000001");
        policy.setCustomerId(1L);
        policy.setPolicyType("HEALTH");
        policy.setPremiumAmount(new BigDecimal("10000.00"));
        policy.setCoverageAmount(new BigDecimal("500000.00"));
        policy.setStartDate(LocalDate.of(2026, 1, 1));
        policy.setEndDate(LocalDate.of(2026, 12, 31));
        policy.setStatus("ACTIVE");
    }

    @AfterEach
    void tearDown() {
        if (testQueueName != null) {
            rabbitAdmin.deleteQueue(testQueueName);
        }
    }

    @Test
    void shouldPublishClaimCreatedEventToRabbitMQ() throws Exception {
        claimEventPublisher.publishClaimCreated(
                claim,
                customer,
                policy
        );

        Message message = rabbitTemplate.receive(
                testQueueName,
                Duration.ofSeconds(10).toMillis()
        );

        assertThat(message)
                .as("Claim-created event should reach the test queue")
                .isNotNull();

        ClaimCreatedEvent event = objectMapper.readValue(
                message.getBody(),
                ClaimCreatedEvent.class
        );

        assertThat(event.getEventId()).isNotNull();
        assertThat(event.getEventType()).isEqualTo("CLAIM_CREATED");
        assertThat(event.getSource()).isEqualTo("claim-service");
        assertThat(event.getTimestamp()).isNotNull();

        assertThat(event.getClaimId()).isEqualTo(100L);
        assertThat(event.getClaimNumber()).isEqualTo("CLM-000001");

        assertThat(event.getCustomerId()).isEqualTo(1L);
        assertThat(event.getCustomerNumber()).isEqualTo("CUS-000001");
        assertThat(event.getCustomerName()).isEqualTo("John Doe");
        assertThat(event.getCustomerEmail()).isEqualTo("john@example.com");

        assertThat(event.getPolicyId()).isEqualTo(10L);
        assertThat(event.getPolicyNumber()).isEqualTo("POL-000001");
        assertThat(event.getPolicyType()).isEqualTo("HEALTH");

        assertThat(event.getClaimType()).isEqualTo("MEDICAL");
        assertThat(event.getClaimAmount())
                .isEqualByComparingTo("100000.00");
        assertThat(event.getDescription()).isEqualTo("Hospitalization");
        assertThat(event.getIncidentDate())
                .isEqualTo(LocalDate.of(2026, 6, 15));
        assertThat(event.getStatus()).isEqualTo("SUBMITTED");
    }

    @Test
    void shouldPublishClaimUpdatedEventToRabbitMQ() throws Exception {
        claim.setClaimAmount(new BigDecimal("120000.00"));
        claim.setDescription("Updated hospitalization details");

        claimEventPublisher.publishClaimUpdated(
                claim,
                customer,
                policy
        );

        Message message = rabbitTemplate.receive(
                testQueueName,
                Duration.ofSeconds(10).toMillis()
        );

        assertThat(message)
                .as("Claim-updated event should reach the test queue")
                .isNotNull();

        ClaimUpdatedEvent event = objectMapper.readValue(
                message.getBody(),
                ClaimUpdatedEvent.class
        );

        assertThat(event.getEventId()).isNotNull();
        assertThat(event.getEventType()).isEqualTo("CLAIM_UPDATED");
        assertThat(event.getSource()).isEqualTo("claim-service");

        assertThat(event.getClaimId()).isEqualTo(100L);
        assertThat(event.getClaimNumber()).isEqualTo("CLM-000001");
        assertThat(event.getClaimAmount())
                .isEqualByComparingTo("120000.00");
        assertThat(event.getDescription())
                .isEqualTo("Updated hospitalization details");
        assertThat(event.getCustomerId()).isEqualTo(1L);
        assertThat(event.getPolicyId()).isEqualTo(10L);
    }

    @Test
    void shouldPublishClaimStatusChangedEventToRabbitMQ()
            throws Exception {

        claim.setStatus(ClaimStatus.APPROVED);

        claimEventPublisher.publishClaimStatusChanged(
                claim,
                customer,
                policy,
                "UNDER_REVIEW"
        );

        Message message = rabbitTemplate.receive(
                testQueueName,
                Duration.ofSeconds(10).toMillis()
        );

        assertThat(message)
                .as("Claim-status event should reach the test queue")
                .isNotNull();

        ClaimStatusChangedEvent event = objectMapper.readValue(
                message.getBody(),
                ClaimStatusChangedEvent.class
        );

        assertThat(event.getEventId()).isNotNull();
        assertThat(event.getEventType())
                .isEqualTo("CLAIM_STATUS_CHANGED");
        assertThat(event.getSource()).isEqualTo("claim-service");

        assertThat(event.getClaimId()).isEqualTo(100L);
        assertThat(event.getClaimNumber()).isEqualTo("CLM-000001");

        assertThat(event.getOldStatus()).isEqualTo("UNDER_REVIEW");
        assertThat(event.getNewStatus()).isEqualTo("APPROVED");

        assertThat(event.getCustomerId()).isEqualTo(1L);
        assertThat(event.getPolicyId()).isEqualTo(10L);
    }
}
