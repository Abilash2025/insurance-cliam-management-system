package com.icms.policy.event;

import com.icms.policy.entity.CustomerCache;
import com.icms.policy.entity.Policy;
import com.icms.policy.enums.PolicyStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;


import java.math.BigDecimal;
import java.time.LocalDate;


import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PolicyEventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private PolicyEventPublisher policyEventPublisher;

    private Policy policy;
    private CustomerCache customerCache;

    @BeforeEach
    void setUp() {


        policy = new Policy();

        policy.setId(1L);
        policy.setPolicyNumber("POL-000001");
        policy.setCustomerId(1L);
        policy.setPolicyType("HEALTH");
        policy.setPremiumAmount(new BigDecimal("5000.00"));
        policy.setCoverageAmount(new BigDecimal("500000.00"));
        policy.setStartDate(LocalDate.of(2026, 1, 1));
        policy.setEndDate(LocalDate.of(2026, 12, 31));
        policy.setStatus(PolicyStatus.ACTIVE);

        customerCache = new CustomerCache();

        customerCache.setId(1L);
        customerCache.setCustomerNumber("CUS-000001");
        customerCache.setFirstName("John");
        customerCache.setLastName("Doe");
        customerCache.setEmail("john.doe@gmail.com");
        customerCache.setPhone("9876543210");
        customerCache.setAddress("Chennai");
    }

    // ---------------------------------------------------------
    // POLICY CREATED
    // ---------------------------------------------------------

    @Test
    void shouldPublishPolicyCreatedEvent() {

        policyEventPublisher.publishPolicyCreated(
                policy,
                customerCache
        );

        ArgumentCaptor<Object> eventCaptor =
                ArgumentCaptor.forClass(Object.class);

        verify(rabbitTemplate, times(1))
                .convertAndSend(
                        eq("policy.exchange"),
                        eq("policy.created"),
                        eventCaptor.capture(),
                        any(CorrelationData.class)
                );

        Object capturedEvent = eventCaptor.getValue();

        assertNotNull(capturedEvent);
        assertInstanceOf(
                PolicyCreatedEvent.class,
                capturedEvent
        );

        PolicyCreatedEvent event =
                (PolicyCreatedEvent) capturedEvent;

        assertNotNull(event.getEventId());
        assertEquals(
                "POLICY_CREATED",
                event.getEventType()
        );
        assertEquals(
                "policy-service",
                event.getSource()
        );

        assertEquals(
                policy.getId(),
                event.getPolicyId()
        );

        assertEquals(
                policy.getPolicyNumber(),
                event.getPolicyNumber()
        );

        assertEquals(
                policy.getCustomerId(),
                event.getCustomerId()
        );

        assertEquals(
                policy.getPolicyType(),
                event.getPolicyType()
        );

        assertEquals(
                policy.getPremiumAmount(),
                event.getPremiumAmount()
        );

        assertEquals(
                policy.getCoverageAmount(),
                event.getCoverageAmount()
        );

        assertEquals(
                policy.getStartDate(),
                event.getStartDate()
        );

        assertEquals(
                policy.getEndDate(),
                event.getEndDate()
        );

        assertEquals(
                policy.getStatus().toString(),
                event.getStatus()
        );

        assertEquals(
                customerCache.getCustomerNumber(),
                event.getCustomerNumber()
        );

    }

    // ---------------------------------------------------------
    // POLICY UPDATED
    // ---------------------------------------------------------

    @Test
    void shouldPublishPolicyUpdatedEvent() {

        policyEventPublisher.publishPolicyUpdated(
                policy,
                customerCache
        );

        ArgumentCaptor<Object> eventCaptor =
                ArgumentCaptor.forClass(Object.class);

        verify(rabbitTemplate, times(1))
                .convertAndSend(
                        eq("policy.exchange"),
                        eq("policy.updated"),
                        eventCaptor.capture(),
                        any(CorrelationData.class)
                );

        Object capturedEvent = eventCaptor.getValue();

        assertInstanceOf(
                PolicyUpdatedEvent.class,
                capturedEvent
        );

        PolicyUpdatedEvent event =
                (PolicyUpdatedEvent) capturedEvent;

        assertNotNull(event.getEventId());

        assertEquals(
                "POLICY_UPDATED",
                event.getEventType()
        );

        assertEquals(
                "policy-service",
                event.getSource()
        );

        assertEquals(
                policy.getId(),
                event.getPolicyId()
        );

        assertEquals(
                policy.getPolicyNumber(),
                event.getPolicyNumber()
        );

        assertEquals(
                policy.getCustomerId(),
                event.getCustomerId()
        );

        assertEquals(
                policy.getPolicyType(),
                event.getPolicyType()
        );

        assertEquals(
                policy.getPremiumAmount(),
                event.getPremiumAmount()
        );

        assertEquals(
                policy.getCoverageAmount(),
                event.getCoverageAmount()
        );

        assertEquals(
                policy.getStartDate(),
                event.getStartDate()
        );

        assertEquals(
                policy.getEndDate(),
                event.getEndDate()
        );

        assertEquals(
                policy.getStatus().toString(),
                event.getStatus()
        );
    }

    // ---------------------------------------------------------
    // POLICY STATUS CHANGED
    // ---------------------------------------------------------

    @Test
    void shouldPublishPolicyStatusChangedEvent() {

        PolicyStatus oldStatus = PolicyStatus.INACTIVE;

        policy.setStatus(PolicyStatus.ACTIVE);

        policyEventPublisher.publishPolicyStatusChanged(
                policy,
                customerCache,
                oldStatus
        );

        ArgumentCaptor<Object> eventCaptor =
                ArgumentCaptor.forClass(Object.class);

        verify(rabbitTemplate, times(1))
                .convertAndSend(
                        eq("policy.exchange"),
                        eq("policy.status"),
                        eventCaptor.capture(),
                        any(CorrelationData.class)
                );

        Object capturedEvent = eventCaptor.getValue();

        assertInstanceOf(
                PolicyStatusChangedEvent.class,
                capturedEvent
        );

        PolicyStatusChangedEvent event =
                (PolicyStatusChangedEvent) capturedEvent;

        assertNotNull(event.getEventId());

        assertEquals(
                "POLICY_STATUS_CHANGED",
                event.getEventType()
        );

        assertEquals(
                "policy-service",
                event.getSource()
        );

        assertEquals(
                policy.getId(),
                event.getPolicyId()
        );

        assertEquals(
                policy.getPolicyNumber(),
                event.getPolicyNumber()
        );

        assertEquals(
                policy.getCustomerId(),
                event.getCustomerId()
        );

        assertEquals(
                "INACTIVE",
                event.getOldStatus()
        );

        assertEquals(
        		"ACTIVE",
                event.getNewStatus()
        );
    }

    // ---------------------------------------------------------
    // EVENT ID
    // ---------------------------------------------------------

    @Test
    void shouldGenerateUniqueEventIdForEachEvent() {

        policyEventPublisher.publishPolicyCreated(
                policy,
                customerCache
        );

        policyEventPublisher.publishPolicyCreated(
                policy,
                customerCache
        );

        ArgumentCaptor<Object> eventCaptor =
                ArgumentCaptor.forClass(Object.class);

        verify(rabbitTemplate, times(2))
                .convertAndSend(
                        eq("policy.exchange"),
                        eq("policy.created"),
                        eventCaptor.capture(),
                        any(CorrelationData.class)
                );

        var events = eventCaptor.getAllValues();

        PolicyCreatedEvent firstEvent =
                (PolicyCreatedEvent) events.get(0);

        PolicyCreatedEvent secondEvent =
                (PolicyCreatedEvent) events.get(1);

        assertNotNull(firstEvent.getEventId());
        assertNotNull(secondEvent.getEventId());

        assertNotEquals(
                firstEvent.getEventId(),
                secondEvent.getEventId()
        );
    }

    // ---------------------------------------------------------
    // RABBIT TEMPLATE INTERACTION
    // ---------------------------------------------------------

    @Test
    void shouldNotPublishAnyOtherMessageWhenPolicyCreated() {

        policyEventPublisher.publishPolicyCreated(
                policy,
                customerCache
        );

        verify(rabbitTemplate, times(1))
        .convertAndSend(
                eq("policy.exchange"),
                eq("policy.created"),
                any(PolicyCreatedEvent.class),
                any(CorrelationData.class)
        );

        verifyNoMoreInteractions(rabbitTemplate);
    }
}