package com.icms.claim.event;

import com.icms.claim.entity.Claim;
import com.icms.claim.entity.CustomerCache;
import com.icms.claim.entity.PolicyCache;
import com.icms.claim.enums.ClaimStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ClaimEventPublisherTest {

    private static final String EXCHANGE = "claim.exchange";
    private static final String SOURCE = "claim-service";
    private static final String TEST_CORRELATION_ID = "test-correlation-id";

    private RabbitTemplate rabbitTemplate;
    private ClaimEventPublisher claimEventPublisher;

    private Claim claim;
    private CustomerCache customer;
    private PolicyCache policy;

    @BeforeEach
    void setUp() {
        rabbitTemplate = mock(RabbitTemplate.class);
        claimEventPublisher = new ClaimEventPublisher(rabbitTemplate);

        claim = new Claim();
        claim.setId(100L);
        claim.setClaimNumber("CLM-000001");
        claim.setCustomerId(1L);
        claim.setPolicyId(10L);
        claim.setClaimType("MEDICAL");
        claim.setClaimAmount(new BigDecimal("100000"));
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
        policy.setPremiumAmount(new BigDecimal("10000"));
        policy.setCoverageAmount(new BigDecimal("500000"));
        policy.setStartDate(LocalDate.of(2026, 1, 1));
        policy.setEndDate(LocalDate.of(2026, 12, 31));
        policy.setStatus("ACTIVE");
    }

    @AfterEach
    void tearDown() {
        MDC.remove("correlationId");
    }

    // ============================================================
    // CLAIM CREATED
    // ============================================================

    @Test
    void shouldPublishClaimCreatedEvent() {
        claimEventPublisher.publishClaimCreated(claim, customer, policy);

        ArgumentCaptor<ClaimCreatedEvent> eventCaptor =
                ArgumentCaptor.forClass(ClaimCreatedEvent.class);

        ArgumentCaptor<CorrelationData> correlationCaptor =
                ArgumentCaptor.forClass(CorrelationData.class);

        verify(rabbitTemplate).convertAndSend(
                eq(EXCHANGE),
                eq("claim.created"),
                eventCaptor.capture(),
                correlationCaptor.capture()
        );

        ClaimCreatedEvent event = eventCaptor.getValue();

        assertNotNull(event.getEventId());
        assertEquals("CLAIM_CREATED", event.getEventType());
        assertEquals(SOURCE, event.getSource());
        assertNotNull(event.getTimestamp());

        assertEquals(100L, event.getClaimId());
        assertEquals("CLM-000001", event.getClaimNumber());

        assertEquals(1L, event.getCustomerId());
        assertEquals("CUS-000001", event.getCustomerNumber());
        assertEquals("John Doe", event.getCustomerName());
        assertEquals("john@example.com", event.getCustomerEmail());

        assertEquals(10L, event.getPolicyId());
        assertEquals("POL-000001", event.getPolicyNumber());
        assertEquals("HEALTH", event.getPolicyType());

        assertEquals("MEDICAL", event.getClaimType());
        assertEquals(new BigDecimal("100000"), event.getClaimAmount());
        assertEquals("Hospitalization", event.getDescription());
        assertEquals(LocalDate.of(2026, 6, 15), event.getIncidentDate());
        assertEquals("SUBMITTED", event.getStatus());

        assertEquals(
                event.getEventId().toString(),
                correlationCaptor.getValue().getId()
        );
    }

    @Test
    void shouldPropagateCorrelationIdWhenClaimIsCreated() {
        MDC.put("correlationId", TEST_CORRELATION_ID);

        claimEventPublisher.publishClaimCreated(claim, customer, policy);

        ArgumentCaptor<ClaimCreatedEvent> eventCaptor =
                ArgumentCaptor.forClass(ClaimCreatedEvent.class);

        verify(rabbitTemplate).convertAndSend(
                eq(EXCHANGE),
                eq("claim.created"),
                eventCaptor.capture(),
                any(CorrelationData.class)
        );

        assertEquals(
                TEST_CORRELATION_ID,
                eventCaptor.getValue().getCorrelationId()
        );
    }

    // ============================================================
    // CLAIM UPDATED
    // ============================================================

    @Test
    void shouldPublishClaimUpdatedEvent() {
        claim.setClaimAmount(new BigDecimal("120000"));
        claim.setDescription("Updated hospitalization details");
        claim.setClaimType("MEDICAL");
        claim.setIncidentDate(LocalDate.of(2026, 6, 20));

        LocalDateTime beforePublishing = LocalDateTime.now();

        claimEventPublisher.publishClaimUpdated(claim, customer, policy);

        LocalDateTime afterPublishing = LocalDateTime.now();

        ArgumentCaptor<ClaimUpdatedEvent> eventCaptor =
                ArgumentCaptor.forClass(ClaimUpdatedEvent.class);

        ArgumentCaptor<CorrelationData> correlationCaptor =
                ArgumentCaptor.forClass(CorrelationData.class);

        verify(rabbitTemplate).convertAndSend(
                eq(EXCHANGE),
                eq("claim.updated"),
                eventCaptor.capture(),
                correlationCaptor.capture()
        );

        ClaimUpdatedEvent event = eventCaptor.getValue();

        assertNotNull(event.getEventId());
        assertEquals("CLAIM_UPDATED", event.getEventType());
        assertEquals(SOURCE, event.getSource());

        assertNotNull(event.getTimestamp());
        assertFalse(event.getTimestamp().isBefore(beforePublishing));
        assertFalse(event.getTimestamp().isAfter(afterPublishing));

        assertEquals(100L, event.getClaimId());
        assertEquals("CLM-000001", event.getClaimNumber());

        assertEquals(1L, event.getCustomerId());
        assertEquals("CUS-000001", event.getCustomerNumber());
        assertEquals("John Doe", event.getCustomerName());
        assertEquals("john@example.com", event.getCustomerEmail());

        assertEquals(10L, event.getPolicyId());
        assertEquals("POL-000001", event.getPolicyNumber());
        assertEquals("HEALTH", event.getPolicyType());

        assertEquals("MEDICAL", event.getClaimType());
        assertEquals(new BigDecimal("120000"), event.getClaimAmount());
        assertEquals(
                "Updated hospitalization details",
                event.getDescription()
        );
        assertEquals(LocalDate.of(2026, 6, 20), event.getIncidentDate());
        assertEquals("SUBMITTED", event.getStatus());

        assertEquals(
                event.getEventId().toString(),
                correlationCaptor.getValue().getId()
        );
    }

    @Test
    void shouldPropagateCorrelationIdWhenClaimIsUpdated() {
        MDC.put("correlationId", TEST_CORRELATION_ID);

        claimEventPublisher.publishClaimUpdated(claim, customer, policy);

        ArgumentCaptor<ClaimUpdatedEvent> eventCaptor =
                ArgumentCaptor.forClass(ClaimUpdatedEvent.class);

        verify(rabbitTemplate).convertAndSend(
                eq(EXCHANGE),
                eq("claim.updated"),
                eventCaptor.capture(),
                any(CorrelationData.class)
        );

        assertEquals(
                TEST_CORRELATION_ID,
                eventCaptor.getValue().getCorrelationId()
        );
    }

    // ============================================================
    // CLAIM STATUS CHANGED
    // ============================================================

    @Test
    void shouldPublishClaimStatusChangedEvent() {
        claim.setStatus(ClaimStatus.APPROVED);

        LocalDateTime beforePublishing = LocalDateTime.now();

        claimEventPublisher.publishClaimStatusChanged(
                claim,
                customer,
                policy,
                "UNDER_REVIEW"
        );

        LocalDateTime afterPublishing = LocalDateTime.now();

        ArgumentCaptor<ClaimStatusChangedEvent> eventCaptor =
                ArgumentCaptor.forClass(ClaimStatusChangedEvent.class);

        ArgumentCaptor<CorrelationData> correlationCaptor =
                ArgumentCaptor.forClass(CorrelationData.class);

        verify(rabbitTemplate).convertAndSend(
                eq(EXCHANGE),
                eq("claim.status"),
                eventCaptor.capture(),
                correlationCaptor.capture()
        );

        ClaimStatusChangedEvent event = eventCaptor.getValue();

        assertNotNull(event.getEventId());
        assertEquals("CLAIM_STATUS_CHANGED", event.getEventType());
        assertEquals(SOURCE, event.getSource());

        assertNotNull(event.getTimestamp());
        assertFalse(event.getTimestamp().isBefore(beforePublishing));
        assertFalse(event.getTimestamp().isAfter(afterPublishing));

        assertEquals(100L, event.getClaimId());
        assertEquals("CLM-000001", event.getClaimNumber());

        assertEquals(1L, event.getCustomerId());
        assertEquals("CUS-000001", event.getCustomerNumber());
        assertEquals("John Doe", event.getCustomerName());
        assertEquals("john@example.com", event.getCustomerEmail());

        assertEquals(10L, event.getPolicyId());
        assertEquals("POL-000001", event.getPolicyNumber());
        assertEquals("HEALTH", event.getPolicyType());

        assertEquals("UNDER_REVIEW", event.getOldStatus());
        assertEquals("APPROVED", event.getNewStatus());

        assertEquals(
                event.getEventId().toString(),
                correlationCaptor.getValue().getId()
        );
    }

    @Test
    void shouldPropagateCorrelationIdWhenClaimStatusChanges() {
        MDC.put("correlationId", TEST_CORRELATION_ID);
        claim.setStatus(ClaimStatus.APPROVED);

        claimEventPublisher.publishClaimStatusChanged(
                claim,
                customer,
                policy,
                "UNDER_REVIEW"
        );

        ArgumentCaptor<ClaimStatusChangedEvent> eventCaptor =
                ArgumentCaptor.forClass(ClaimStatusChangedEvent.class);

        verify(rabbitTemplate).convertAndSend(
                eq(EXCHANGE),
                eq("claim.status"),
                eventCaptor.capture(),
                any(CorrelationData.class)
        );

        assertEquals(
                TEST_CORRELATION_ID,
                eventCaptor.getValue().getCorrelationId()
        );
    }

    // ============================================================
    // VERIFY ONLY EXPECTED MESSAGE IS PUBLISHED
    // ============================================================

    @Test
    void shouldPublishOnlyOneMessageWhenClaimIsCreated() {
        claimEventPublisher.publishClaimCreated(claim, customer, policy);

        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(EXCHANGE),
                eq("claim.created"),
                any(ClaimCreatedEvent.class),
                any(CorrelationData.class)
        );

        verifyNoMoreInteractions(rabbitTemplate);
    }

    @Test
    void shouldPublishOnlyOneMessageWhenClaimIsUpdated() {
        claimEventPublisher.publishClaimUpdated(claim, customer, policy);

        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(EXCHANGE),
                eq("claim.updated"),
                any(ClaimUpdatedEvent.class),
                any(CorrelationData.class)
        );

        verifyNoMoreInteractions(rabbitTemplate);
    }

    @Test
    void shouldPublishOnlyOneMessageWhenClaimStatusChanges() {
        claim.setStatus(ClaimStatus.REJECTED);

        claimEventPublisher.publishClaimStatusChanged(
                claim,
                customer,
                policy,
                "UNDER_REVIEW"
        );

        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(EXCHANGE),
                eq("claim.status"),
                any(ClaimStatusChangedEvent.class),
                any(CorrelationData.class)
        );

        verifyNoMoreInteractions(rabbitTemplate);
    }
}