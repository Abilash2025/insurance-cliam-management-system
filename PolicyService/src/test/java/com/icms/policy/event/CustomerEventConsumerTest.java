package com.icms.policy.event;

import com.icms.policy.entity.CustomerCache;
import com.icms.policy.repository.CustomerCacheRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerEventConsumerTest {

    @Mock
    private CustomerCacheRepository customerCacheRepository;

    @InjectMocks
    private CustomerEventConsumer customerEventConsumer;

    private Long customerId;
    private UUID eventId;
    private String correlationId;

    @BeforeEach
    void setUp() {
        customerId = 1L;
        eventId = UUID.randomUUID();
        correlationId = UUID.randomUUID().toString();
    }

    @Test
    void shouldCreateCustomerCacheWhenCustomerCreatedEventIsReceived() {

        CustomerCreatedEvent event = new CustomerCreatedEvent();

        event.setEventId(eventId);
        event.setEventType("CUSTOMER_CREATED");
        event.setSource("customer-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(correlationId);

        event.setCustomerId(customerId);
        event.setCustomerNumber("CUS-000001");
        event.setFirstName("John");
        event.setLastName("Doe");
        event.setEmail("john.doe@gmail.com");
        event.setPhone("9876543210");
        event.setAddress("Chennai");

        customerEventConsumer.handleCustomerCreated(event);

        ArgumentCaptor<CustomerCache> captor =
                ArgumentCaptor.forClass(CustomerCache.class);

        verify(customerCacheRepository, times(1))
                .save(captor.capture());

        CustomerCache savedCache = captor.getValue();

        assertEquals(customerId, savedCache.getId());
        assertEquals("CUS-000001", savedCache.getCustomerNumber());
        assertEquals("John", savedCache.getFirstName());
        assertEquals("Doe", savedCache.getLastName());
        assertEquals("john.doe@gmail.com", savedCache.getEmail());
        assertEquals("9876543210", savedCache.getPhone());
        assertEquals("Chennai", savedCache.getAddress());
    }

    @Test
    void shouldUpdateExistingCustomerCacheWhenCustomerUpdatedEventIsReceived() {

        CustomerCache existingCache = new CustomerCache();

        existingCache.setId(customerId);
        existingCache.setCustomerNumber("CUS-000001");
        existingCache.setFirstName("John");
        existingCache.setLastName("Doe");
        existingCache.setEmail("old@gmail.com");
        existingCache.setPhone("9876543210");
        existingCache.setAddress("Old Address");

        when(customerCacheRepository.findById(customerId))
                .thenReturn(Optional.of(existingCache));

        CustomerUpdatedEvent event = new CustomerUpdatedEvent();

        event.setEventId(eventId);
        event.setEventType("CUSTOMER_UPDATED");
        event.setSource("customer-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(correlationId);

        event.setCustomerId(customerId);
        event.setCustomerNumber("CUS-000001");
        event.setFirstName("John");
        event.setLastName("Smith");
        event.setEmail("john.smith@gmail.com");
        event.setPhone("9123456789");
        event.setAddress("New Address");

        customerEventConsumer.handleCustomerUpdated(event);

        verify(customerCacheRepository, times(1))
                .findById(customerId);

        ArgumentCaptor<CustomerCache> captor =
                ArgumentCaptor.forClass(CustomerCache.class);

        verify(customerCacheRepository, times(1))
                .save(captor.capture());

        CustomerCache updatedCache = captor.getValue();

        assertEquals(customerId, updatedCache.getId());
        assertEquals("CUS-000001", updatedCache.getCustomerNumber());
        assertEquals("John", updatedCache.getFirstName());
        assertEquals("Smith", updatedCache.getLastName());
        assertEquals("john.smith@gmail.com", updatedCache.getEmail());
        assertEquals("9123456789", updatedCache.getPhone());
        assertEquals("New Address", updatedCache.getAddress());
    }

    @Test
    void shouldCreateCustomerCacheWhenCustomerUpdatedEventIsReceivedAndCacheDoesNotExist() {

        when(customerCacheRepository.findById(customerId))
                .thenReturn(Optional.empty());

        CustomerUpdatedEvent event = new CustomerUpdatedEvent();

        event.setEventId(eventId);
        event.setEventType("CUSTOMER_UPDATED");
        event.setSource("customer-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(correlationId);

        event.setCustomerId(customerId);
        event.setCustomerNumber("CUS-000002");
        event.setFirstName("Jane");
        event.setLastName("Doe");
        event.setEmail("jane.doe@gmail.com");
        event.setPhone("9876543210");
        event.setAddress("Bangalore");

        customerEventConsumer.handleCustomerUpdated(event);

        verify(customerCacheRepository, times(1))
                .findById(customerId);

        ArgumentCaptor<CustomerCache> captor =
                ArgumentCaptor.forClass(CustomerCache.class);

        verify(customerCacheRepository, times(1))
                .save(captor.capture());

        CustomerCache createdCache = captor.getValue();

        assertEquals(customerId, createdCache.getId());
        assertEquals("CUS-000002", createdCache.getCustomerNumber());
        assertEquals("Jane", createdCache.getFirstName());
        assertEquals("Doe", createdCache.getLastName());
        assertEquals("jane.doe@gmail.com", createdCache.getEmail());
        assertEquals("9876543210", createdCache.getPhone());
        assertEquals("Bangalore", createdCache.getAddress());
    }

    @Test
    void shouldHandleCustomerStatusChangedEventWithoutUpdatingCache() {

        CustomerStatusChangedEvent event =
                new CustomerStatusChangedEvent();

        event.setEventId(eventId);
        event.setEventType("CUSTOMER_STATUS_CHANGED");
        event.setSource("customer-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(correlationId);

        event.setCustomerId(customerId);
        event.setCustomerNumber("CUS-000001");
        event.setOldStatus("ACTIVE");
        event.setNewStatus("INACTIVE");

        customerEventConsumer.handleCustomerStatusChanged(event);

        verifyNoInteractions(customerCacheRepository);
    }
}