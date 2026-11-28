package com.icms.customer.event;

import com.icms.customer.config.RabbitMQConfig;
import com.icms.customer.entity.Customer;
import com.icms.customer.enums.CustomerStatus;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CustomerEventPublisherTest {

    private RabbitTemplate rabbitTemplate;

    private CustomerEventPublisher customerEventPublisher;

    private Customer customer;

    @BeforeEach
    void setUp() {

        rabbitTemplate = mock(RabbitTemplate.class);

        customerEventPublisher =
                new CustomerEventPublisher(rabbitTemplate);

        customer = new Customer();

        customer.setId(1L);
        customer.setCustomerNumber("CUS-000001");
        customer.setFirstName("John");
        customer.setLastName("Doe");
        customer.setEmail("john.doe@example.com");
        customer.setPhone("9876543210");
        customer.setDateOfBirth(LocalDate.of(1995, 5, 10));
        customer.setAddress("Chennai");
        customer.setStatus(CustomerStatus.ACTIVE);

        MDC.put("correlationId", "test-correlation-id");
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    // ============================================================
    // CUSTOMER CREATED EVENT
    // ============================================================

    @Test
    void publishCustomerCreated_shouldPublishCorrectEvent() {

        ArgumentCaptor<CustomerCreatedEvent> eventCaptor =
                ArgumentCaptor.forClass(CustomerCreatedEvent.class);

        ArgumentCaptor<CorrelationData> correlationCaptor =
                ArgumentCaptor.forClass(CorrelationData.class);

        LocalDateTime beforePublish = LocalDateTime.now();

        customerEventPublisher.publishCustomerCreated(customer);

        LocalDateTime afterPublish = LocalDateTime.now();

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.CUSTOMER_EXCHANGE),
                eq(RabbitMQConfig.CUSTOMER_CREATED_ROUTING_KEY),
                eventCaptor.capture(),
                correlationCaptor.capture()
        );

        CustomerCreatedEvent event = eventCaptor.getValue();

        assertThat(event).isNotNull();

        assertThat(event.getEventId()).isNotNull();
        assertThat(event.getEventType()).isEqualTo("CUSTOMER_CREATED");
        assertThat(event.getSource()).isEqualTo("customer-service");

        assertThat(event.getTimestamp())
                .isNotNull()
                .isBetween(beforePublish, afterPublish);

        assertThat(event.getCorrelationId())
                .isEqualTo("test-correlation-id");

        assertThat(event.getCustomerId()).isEqualTo(1L);
        assertThat(event.getCustomerNumber()).isEqualTo("CUS-000001");
        assertThat(event.getFirstName()).isEqualTo("John");
        assertThat(event.getLastName()).isEqualTo("Doe");
        assertThat(event.getEmail()).isEqualTo("john.doe@example.com");
        assertThat(event.getPhone()).isEqualTo("9876543210");
        assertThat(event.getAddress()).isEqualTo("Chennai");

        CorrelationData correlationData = correlationCaptor.getValue();

        assertThat(correlationData).isNotNull();
        assertThat(correlationData.getId())
                .isEqualTo(event.getEventId().toString());
    }

    @Test
    void publishCustomerCreated_shouldGenerateUniqueEventIds() {

        ArgumentCaptor<CustomerCreatedEvent> eventCaptor =
                ArgumentCaptor.forClass(CustomerCreatedEvent.class);

        customerEventPublisher.publishCustomerCreated(customer);
        customerEventPublisher.publishCustomerCreated(customer);

        verify(rabbitTemplate, times(2)).convertAndSend(
                eq(RabbitMQConfig.CUSTOMER_EXCHANGE),
                eq(RabbitMQConfig.CUSTOMER_CREATED_ROUTING_KEY),
                eventCaptor.capture(),
                any(CorrelationData.class)
        );

        List<CustomerCreatedEvent> events = eventCaptor.getAllValues();

        assertThat(events).hasSize(2);

        assertThat(events.get(0).getEventId())
                .isNotEqualTo(events.get(1).getEventId());
    }

    // ============================================================
    // CUSTOMER UPDATED EVENT
    // ============================================================

    @Test
    void publishCustomerUpdated_shouldPublishCorrectEvent() {

        ArgumentCaptor<CustomerUpdatedEvent> eventCaptor =
                ArgumentCaptor.forClass(CustomerUpdatedEvent.class);

        ArgumentCaptor<CorrelationData> correlationCaptor =
                ArgumentCaptor.forClass(CorrelationData.class);

        LocalDateTime beforePublish = LocalDateTime.now();

        customerEventPublisher.publishCustomerUpdated(customer);

        LocalDateTime afterPublish = LocalDateTime.now();

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.CUSTOMER_EXCHANGE),
                eq(RabbitMQConfig.CUSTOMER_UPDATED_ROUTING_KEY),
                eventCaptor.capture(),
                correlationCaptor.capture()
        );

        CustomerUpdatedEvent event = eventCaptor.getValue();

        assertThat(event).isNotNull();

        assertThat(event.getEventId()).isNotNull();
        assertThat(event.getEventType()).isEqualTo("CUSTOMER_UPDATED");
        assertThat(event.getSource()).isEqualTo("customer-service");

        assertThat(event.getTimestamp())
                .isNotNull()
                .isBetween(beforePublish, afterPublish);

        assertThat(event.getCorrelationId())
                .isEqualTo("test-correlation-id");

        assertThat(event.getCustomerId()).isEqualTo(1L);
        assertThat(event.getCustomerNumber()).isEqualTo("CUS-000001");
        assertThat(event.getFirstName()).isEqualTo("John");
        assertThat(event.getLastName()).isEqualTo("Doe");
        assertThat(event.getEmail()).isEqualTo("john.doe@example.com");
        assertThat(event.getPhone()).isEqualTo("9876543210");
        assertThat(event.getAddress()).isEqualTo("Chennai");

        CorrelationData correlationData = correlationCaptor.getValue();

        assertThat(correlationData).isNotNull();
        assertThat(correlationData.getId())
                .isEqualTo(event.getEventId().toString());
    }

    // ============================================================
    // CUSTOMER STATUS CHANGED EVENT
    // ============================================================

    @Test
    void publishCustomerStatusChanged_shouldPublishCorrectEvent() {

        CustomerStatus oldStatus = CustomerStatus.INACTIVE;

        customer.setStatus(CustomerStatus.ACTIVE);

        ArgumentCaptor<CustomerStatusChangedEvent> eventCaptor =
                ArgumentCaptor.forClass(CustomerStatusChangedEvent.class);

        ArgumentCaptor<CorrelationData> correlationCaptor =
                ArgumentCaptor.forClass(CorrelationData.class);

        LocalDateTime beforePublish = LocalDateTime.now();

        customerEventPublisher.publishCustomerStatusChanged(
                customer,
                oldStatus
        );

        LocalDateTime afterPublish = LocalDateTime.now();

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.CUSTOMER_EXCHANGE),
                eq(RabbitMQConfig.CUSTOMER_STATUS_ROUTING_KEY),
                eventCaptor.capture(),
                correlationCaptor.capture()
        );

        CustomerStatusChangedEvent event = eventCaptor.getValue();

        assertThat(event).isNotNull();

        assertThat(event.getEventId()).isNotNull();
        assertThat(event.getEventType())
                .isEqualTo("CUSTOMER_STATUS_CHANGED");
        assertThat(event.getSource()).isEqualTo("customer-service");

        assertThat(event.getTimestamp())
                .isNotNull()
                .isBetween(beforePublish, afterPublish);

        assertThat(event.getCorrelationId())
                .isEqualTo("test-correlation-id");

        assertThat(event.getCustomerId()).isEqualTo(1L);
        assertThat(event.getCustomerNumber()).isEqualTo("CUS-000001");
        assertThat(event.getEmail()).isEqualTo("john.doe@example.com");

        assertThat(event.getOldStatus()).isEqualTo("INACTIVE");
        assertThat(event.getNewStatus()).isEqualTo("ACTIVE");

        CorrelationData correlationData = correlationCaptor.getValue();

        assertThat(correlationData).isNotNull();
        assertThat(correlationData.getId())
                .isEqualTo(event.getEventId().toString());
    }

    // ============================================================
    // CORRELATION ID HANDLING
    // ============================================================

    @Test
    void publishCustomerCreated_shouldAllowMissingCorrelationId() {

        MDC.remove("correlationId");

        ArgumentCaptor<CustomerCreatedEvent> eventCaptor =
                ArgumentCaptor.forClass(CustomerCreatedEvent.class);

        ArgumentCaptor<CorrelationData> correlationCaptor =
                ArgumentCaptor.forClass(CorrelationData.class);

        customerEventPublisher.publishCustomerCreated(customer);

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.CUSTOMER_EXCHANGE),
                eq(RabbitMQConfig.CUSTOMER_CREATED_ROUTING_KEY),
                eventCaptor.capture(),
                correlationCaptor.capture()
        );

        CustomerCreatedEvent event = eventCaptor.getValue();

        assertThat(event).isNotNull();
        assertThat(event.getEventId()).isNotNull();

        // Correlation ID comes directly from MDC, so it is null
        // when no correlation ID is present in the logging context.
        assertThat(event.getCorrelationId()).isNull();

        // RabbitMQ correlation data uses the event ID independently
        // of the MDC correlation ID.
        assertThat(correlationCaptor.getValue()).isNotNull();
        assertThat(correlationCaptor.getValue().getId())
                .isEqualTo(event.getEventId().toString());
    }

    // ============================================================
    // CORRELATION DATA
    // ============================================================

    @Test
    void publishCustomerUpdated_shouldUseEventIdAsRabbitCorrelationId() {

        ArgumentCaptor<CustomerUpdatedEvent> eventCaptor =
                ArgumentCaptor.forClass(CustomerUpdatedEvent.class);

        ArgumentCaptor<CorrelationData> correlationCaptor =
                ArgumentCaptor.forClass(CorrelationData.class);

        customerEventPublisher.publishCustomerUpdated(customer);

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.CUSTOMER_EXCHANGE),
                eq(RabbitMQConfig.CUSTOMER_UPDATED_ROUTING_KEY),
                eventCaptor.capture(),
                correlationCaptor.capture()
        );

        CustomerUpdatedEvent event = eventCaptor.getValue();
        CorrelationData correlationData = correlationCaptor.getValue();

        assertThat(event.getEventId()).isNotNull();
        assertThat(correlationData).isNotNull();

        assertThat(correlationData.getId())
                .isEqualTo(event.getEventId().toString());
    }

    @Test
    void publishCustomerStatusChanged_shouldUseEventIdAsRabbitCorrelationId() {

        customer.setStatus(CustomerStatus.INACTIVE);

        ArgumentCaptor<CustomerStatusChangedEvent> eventCaptor =
                ArgumentCaptor.forClass(CustomerStatusChangedEvent.class);

        ArgumentCaptor<CorrelationData> correlationCaptor =
                ArgumentCaptor.forClass(CorrelationData.class);

        customerEventPublisher.publishCustomerStatusChanged(
                customer,
                CustomerStatus.ACTIVE
        );

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.CUSTOMER_EXCHANGE),
                eq(RabbitMQConfig.CUSTOMER_STATUS_ROUTING_KEY),
                eventCaptor.capture(),
                correlationCaptor.capture()
        );

        CustomerStatusChangedEvent event = eventCaptor.getValue();
        CorrelationData correlationData = correlationCaptor.getValue();

        assertThat(event.getEventId()).isNotNull();
        assertThat(correlationData).isNotNull();

        assertThat(correlationData.getId())
                .isEqualTo(event.getEventId().toString());
    }
}