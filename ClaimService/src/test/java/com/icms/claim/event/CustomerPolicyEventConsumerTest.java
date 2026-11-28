package com.icms.claim.event;

import com.icms.claim.entity.CustomerCache;
import com.icms.claim.entity.PolicyCache;
import com.icms.claim.repository.CustomerCacheRepository;
import com.icms.claim.repository.PolicyCacheRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomerPolicyEventConsumerTest {

	private CustomerCacheRepository customerCacheRepository;
	private PolicyCacheRepository policyCacheRepository;

	private CustomerPolicyEventConsumer consumer;

	@BeforeEach
	void setUp() {

		customerCacheRepository = mock(CustomerCacheRepository.class);

		policyCacheRepository = mock(PolicyCacheRepository.class);

		consumer = new CustomerPolicyEventConsumer(customerCacheRepository, policyCacheRepository);
	}

	// ============================================================
	// CUSTOMER CREATED
	// ============================================================

	@Test
	void shouldCreateCustomerCacheWhenCustomerCreatedEventReceived() {

		CustomerCreatedEvent event = createCustomerCreatedEvent();

		consumer.handleCustomerCreated(event);

		ArgumentCaptor<CustomerCache> captor = ArgumentCaptor.forClass(CustomerCache.class);

		verify(customerCacheRepository).save(captor.capture());

		CustomerCache savedCustomer = captor.getValue();

		assertEquals(1L, savedCustomer.getId());

		assertEquals("CUS-000001", savedCustomer.getCustomerNumber());

		assertEquals("John", savedCustomer.getFirstName());

		assertEquals("Doe", savedCustomer.getLastName());

		assertEquals("john@example.com", savedCustomer.getEmail());

		assertEquals("9876543210", savedCustomer.getPhone());

	}

	@Test
	void shouldNotInteractWithPolicyRepositoryWhenCustomerCreated() {
		// Arrange
		CustomerCreatedEvent event = createCustomerCreatedEvent();

		// Act
		consumer.handleCustomerCreated(event);

		// Assert
		verify(customerCacheRepository, times(1)).save(any(CustomerCache.class));

		verifyNoInteractions(policyCacheRepository);

	}

	// ============================================================
	// CUSTOMER UPDATED
	// ============================================================

	@Test
	void shouldUpdateExistingCustomerCacheWhenCustomerUpdated() {

		CustomerCache existingCustomer = createCustomerCache();

		CustomerUpdatedEvent event = createCustomerUpdatedEvent();

		when(customerCacheRepository.findById(1L)).thenReturn(Optional.of(existingCustomer));

		consumer.handleCustomerUpdated(event);

		assertEquals("Jane", existingCustomer.getFirstName());

		assertEquals("Doe", existingCustomer.getLastName());

		assertEquals("jane@example.com", existingCustomer.getEmail());

		assertEquals("9123456789", existingCustomer.getPhone());

		verify(customerCacheRepository).save(existingCustomer);
	}

	// ============================================================
	// CUSTOMER UPDATED - CACHE DOES NOT EXIST
	// ============================================================

	@Test
	void shouldCreateCustomerCacheWhenUpdatedEventHasNoExistingCache() {

		CustomerUpdatedEvent event = createCustomerUpdatedEvent();

		when(customerCacheRepository.findById(1L)).thenReturn(Optional.empty());

		consumer.handleCustomerUpdated(event);

		ArgumentCaptor<CustomerCache> captor = ArgumentCaptor.forClass(CustomerCache.class);

		verify(customerCacheRepository).save(captor.capture());

		CustomerCache savedCustomer = captor.getValue();

		assertEquals(1L, savedCustomer.getId());

		assertEquals("CUS-000001", savedCustomer.getCustomerNumber());

		assertEquals("Jane", savedCustomer.getFirstName());

		assertEquals("jane@example.com", savedCustomer.getEmail());
	}

	// ============================================================
	// CUSTOMER STATUS CHANGED
	// ============================================================

	@Test
	void shouldHandleCustomerStatusChangedEventWithoutSaving() {

		CustomerStatusChangedEvent event = new CustomerStatusChangedEvent();

		event.setEventId(UUID.randomUUID());
		event.setEventType("CUSTOMER_STATUS_CHANGED");
		event.setSource("customer-service");
		event.setCustomerId(1L);
		event.setCustomerNumber("CUS-000001");
		event.setOldStatus("ACTIVE");
		event.setNewStatus("INACTIVE");

		consumer.handleCustomerStatusChanged(event);

		verifyNoInteractions(customerCacheRepository, policyCacheRepository);
	}

	// ============================================================
	// POLICY CREATED
	// ============================================================

	@Test
	void shouldCreatePolicyCacheWhenPolicyCreatedEventReceived() {

		PolicyCreatedEvent event = createPolicyCreatedEvent();

		consumer.handlePolicyCreated(event);

		ArgumentCaptor<PolicyCache> captor = ArgumentCaptor.forClass(PolicyCache.class);

		verify(policyCacheRepository).save(captor.capture());

		PolicyCache savedPolicy = captor.getValue();

		assertEquals(10L, savedPolicy.getId());

		assertEquals("POL-000001", savedPolicy.getPolicyNumber());

		assertEquals(1L, savedPolicy.getCustomerId());

		assertEquals("HEALTH", savedPolicy.getPolicyType());

		assertEquals(new BigDecimal("10000"), savedPolicy.getPremiumAmount());

		assertEquals(new BigDecimal("500000"), savedPolicy.getCoverageAmount());

		assertEquals(LocalDate.of(2026, 1, 1), savedPolicy.getStartDate());

		assertEquals(LocalDate.of(2026, 12, 31), savedPolicy.getEndDate());

		assertEquals("ACTIVE", savedPolicy.getStatus());
	}

	@Test
	void shouldNotInteractWithCustomerRepositoryWhenPolicyCreated() {
		// Arrange
		PolicyCreatedEvent event = createPolicyCreatedEvent();

		// Act
		consumer.handlePolicyCreated(event);

		// Assert
		verify(policyCacheRepository, times(1)).save(any(PolicyCache.class));

		verifyNoInteractions(customerCacheRepository);

	}

	// ============================================================
	// POLICY UPDATED
	// ============================================================

	@Test
	void shouldUpdateExistingPolicyCacheWhenPolicyUpdated() {

		PolicyCache existingPolicy = createPolicyCache();

		PolicyUpdatedEvent event = createPolicyUpdatedEvent();

		when(policyCacheRepository.findById(10L)).thenReturn(Optional.of(existingPolicy));

		consumer.handlePolicyUpdated(event);

		assertEquals("AUTO", existingPolicy.getPolicyType());

		assertEquals(new BigDecimal("15000"), existingPolicy.getPremiumAmount());

		assertEquals(new BigDecimal("750000"), existingPolicy.getCoverageAmount());

		assertEquals(LocalDate.of(2026, 2, 1), existingPolicy.getStartDate());

		assertEquals(LocalDate.of(2027, 1, 31), existingPolicy.getEndDate());

		verify(policyCacheRepository).save(existingPolicy);
	}

	// ============================================================
	// POLICY UPDATED - CACHE DOES NOT EXIST
	// ============================================================

	@Test
	void shouldCreatePolicyCacheWhenUpdatedEventHasNoExistingCache() {

		PolicyUpdatedEvent event = createPolicyUpdatedEvent();

		when(policyCacheRepository.findById(10L)).thenReturn(Optional.empty());

		consumer.handlePolicyUpdated(event);

		ArgumentCaptor<PolicyCache> captor = ArgumentCaptor.forClass(PolicyCache.class);

		verify(policyCacheRepository).save(captor.capture());

		PolicyCache savedPolicy = captor.getValue();

		assertEquals(10L, savedPolicy.getId());

		assertEquals("POL-000001", savedPolicy.getPolicyNumber());

		assertEquals("AUTO", savedPolicy.getPolicyType());

		assertEquals("ACTIVE", savedPolicy.getStatus());
	}

	// ============================================================
	// POLICY STATUS CHANGED
	// ============================================================

	@Test
	void shouldUpdatePolicyStatusWhenPolicyStatusChanged() {

		PolicyCache existingPolicy = createPolicyCache();

		PolicyStatusChangedEvent event = new PolicyStatusChangedEvent();

		event.setEventId(UUID.randomUUID());
		event.setEventType("POLICY_STATUS_CHANGED");
		event.setSource("policy-service");
		event.setPolicyId(10L);
		event.setPolicyNumber("POL-000001");
		event.setCustomerId(1L);
		event.setCustomerNumber("CUS-000001");
		event.setOldStatus("ACTIVE");
		event.setNewStatus("INACTIVE");

		when(policyCacheRepository.findById(10L)).thenReturn(Optional.of(existingPolicy));

		consumer.handlePolicyStatusChanged(event);

		assertEquals("INACTIVE", existingPolicy.getStatus());

		verify(policyCacheRepository).save(existingPolicy);
	}

	@Test
	void shouldNotSavePolicyWhenPolicyStatusCacheDoesNotExist() {

		PolicyStatusChangedEvent event = new PolicyStatusChangedEvent();

		event.setEventId(UUID.randomUUID());
		event.setEventType("POLICY_STATUS_CHANGED");
		event.setSource("policy-service");
		event.setPolicyId(999L);
		event.setPolicyNumber("POL-999999");
		event.setCustomerId(1L);
		event.setCustomerNumber("CUS-000001");
		event.setOldStatus("ACTIVE");
		event.setNewStatus("INACTIVE");

		when(policyCacheRepository.findById(999L)).thenReturn(Optional.empty());

		consumer.handlePolicyStatusChanged(event);

		verify(policyCacheRepository, never()).save(any());
	}

	@Test
	void shouldPreserveOtherPolicyFieldsWhenStatusChanges() {
		// Arrange
		PolicyCache existingPolicy = createPolicyCache();

		// Capture the original field values
		Long originalId = existingPolicy.getId();
		String originalPolicyNumber = existingPolicy.getPolicyNumber();
		Long originalCustomerId = existingPolicy.getCustomerId();
		String originalPolicyType = existingPolicy.getPolicyType();
		BigDecimal originalPremiumAmount = existingPolicy.getPremiumAmount();
		BigDecimal originalCoverageAmount = existingPolicy.getCoverageAmount();
		LocalDate originalStartDate = existingPolicy.getStartDate();
		LocalDate originalEndDate = existingPolicy.getEndDate();

		PolicyStatusChangedEvent event = new PolicyStatusChangedEvent();
		event.setEventId(UUID.randomUUID());
		event.setEventType("POLICY_STATUS_CHANGED");
		event.setSource("policy-service");
		event.setPolicyId(originalId);
		event.setPolicyNumber(originalPolicyNumber);
		event.setCustomerId(originalCustomerId);
		event.setCustomerNumber("CUS-000001");
		event.setOldStatus("ACTIVE");
		event.setNewStatus("INACTIVE");

		when(policyCacheRepository.findById(originalId)).thenReturn(Optional.of(existingPolicy));

		// Act
		consumer.handlePolicyStatusChanged(event);

		// Assert: only the status should change
		assertEquals("INACTIVE", existingPolicy.getStatus());
		assertEquals(originalId, existingPolicy.getId());
		assertEquals(originalPolicyNumber, existingPolicy.getPolicyNumber());
		assertEquals(originalCustomerId, existingPolicy.getCustomerId());
		assertEquals(originalPolicyType, existingPolicy.getPolicyType());
		assertEquals(originalPremiumAmount, existingPolicy.getPremiumAmount());
		assertEquals(originalCoverageAmount, existingPolicy.getCoverageAmount());
		assertEquals(originalStartDate, existingPolicy.getStartDate());
		assertEquals(originalEndDate, existingPolicy.getEndDate());

		verify(policyCacheRepository, times(1)).findById(originalId);
		verify(policyCacheRepository, times(1)).save(existingPolicy);

		verifyNoInteractions(customerCacheRepository);

	}

	// ============================================================
	// TEST DATA
	// ============================================================

	private CustomerCache createCustomerCache() {

		CustomerCache customer = new CustomerCache();

		customer.setId(1L);
		customer.setCustomerNumber("CUS-000001");
		customer.setFirstName("John");
		customer.setLastName("Doe");
		customer.setEmail("john@example.com");
		customer.setPhone("9876543210");

		return customer;
	}

	private CustomerCreatedEvent createCustomerCreatedEvent() {

		CustomerCreatedEvent event = new CustomerCreatedEvent();

		event.setEventId(UUID.randomUUID());
		event.setEventType("CUSTOMER_CREATED");
		event.setSource("customer-service");
		event.setCustomerId(1L);
		event.setCustomerNumber("CUS-000001");
		event.setFirstName("John");
		event.setLastName("Doe");
		event.setEmail("john@example.com");
		event.setPhone("9876543210");

		return event;
	}

	private CustomerUpdatedEvent createCustomerUpdatedEvent() {

		CustomerUpdatedEvent event = new CustomerUpdatedEvent();

		event.setEventId(UUID.randomUUID());
		event.setEventType("CUSTOMER_UPDATED");
		event.setSource("customer-service");
		event.setCustomerId(1L);
		event.setCustomerNumber("CUS-000001");
		event.setFirstName("Jane");
		event.setLastName("Doe");
		event.setEmail("jane@example.com");
		event.setPhone("9123456789");

		return event;
	}

	private PolicyCache createPolicyCache() {

		PolicyCache policy = new PolicyCache();

		policy.setId(10L);
		policy.setPolicyNumber("POL-000001");
		policy.setCustomerId(1L);
		policy.setPolicyType("HEALTH");
		policy.setPremiumAmount(new BigDecimal("10000"));
		policy.setCoverageAmount(new BigDecimal("500000"));
		policy.setStartDate(LocalDate.of(2026, 1, 1));
		policy.setEndDate(LocalDate.of(2026, 12, 31));
		policy.setStatus("ACTIVE");

		return policy;
	}

	private PolicyCreatedEvent createPolicyCreatedEvent() {

		PolicyCreatedEvent event = new PolicyCreatedEvent();

		event.setEventId(UUID.randomUUID());
		event.setEventType("POLICY_CREATED");
		event.setSource("policy-service");
		event.setPolicyId(10L);
		event.setPolicyNumber("POL-000001");
		event.setCustomerId(1L);
		event.setCustomerNumber("CUS-000001");
		event.setPolicyType("HEALTH");
		event.setPremiumAmount(new BigDecimal("10000"));
		event.setCoverageAmount(new BigDecimal("500000"));
		event.setStartDate(LocalDate.of(2026, 1, 1));
		event.setEndDate(LocalDate.of(2026, 12, 31));
		event.setStatus("ACTIVE");

		return event;
	}

	private PolicyUpdatedEvent createPolicyUpdatedEvent() {

		PolicyUpdatedEvent event = new PolicyUpdatedEvent();

		event.setEventId(UUID.randomUUID());
		event.setEventType("POLICY_UPDATED");
		event.setSource("policy-service");
		event.setPolicyId(10L);
		event.setPolicyNumber("POL-000001");
		event.setCustomerId(1L);
		event.setCustomerNumber("CUS-000001");
		event.setPolicyType("AUTO");
		event.setPremiumAmount(new BigDecimal("15000"));
		event.setCoverageAmount(new BigDecimal("750000"));
		event.setStartDate(LocalDate.of(2026, 2, 1));
		event.setEndDate(LocalDate.of(2027, 1, 31));
		event.setStatus("ACTIVE");

		return event;
	}
}