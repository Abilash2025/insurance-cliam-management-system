package com.icms.policy.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.icms.policy.entity.CustomerCache;
import com.icms.policy.event.CustomerCreatedEvent;
import com.icms.policy.event.CustomerStatusChangedEvent;
import com.icms.policy.event.CustomerUpdatedEvent;
import com.icms.policy.repository.CustomerCacheRepository;

@SpringBootTest(properties = { "spring.rabbitmq.listener.simple.auto-startup=true",
		"spring.rabbitmq.listener.direct.auto-startup=true" })
@ActiveProfiles("test")
class CustomerEventConsumerRabbitMQIntegrationTest {

	private static final long CUSTOMER_ID = 987651L;

	@Autowired
	private RabbitTemplate rabbitTemplate;

	@Autowired
	private CustomerCacheRepository customerCacheRepository;

	@BeforeEach
	void cleanUp() {
		customerCacheRepository.deleteById(CUSTOMER_ID);
		customerCacheRepository.deleteById(CUSTOMER_ID + 1);
		customerCacheRepository.deleteById(CUSTOMER_ID + 2);
	}

	@Test
	void shouldConsumeCustomerCreatedEventAndPersistCustomer() {
		CustomerCreatedEvent event = new CustomerCreatedEvent();

		event.setEventId(UUID.randomUUID());
		event.setEventType("CUSTOMER_CREATED");
		event.setSource("customer-service");
		event.setTimestamp(LocalDateTime.now());
		event.setCorrelationId(UUID.randomUUID().toString());

		event.setCustomerId(CUSTOMER_ID);
		event.setCustomerNumber("CUS-IT-987651");
		event.setFirstName("Integration");
		event.setLastName("Created");
		event.setEmail("created.integration@example.com");
		event.setPhone("9000000001");
		event.setAddress("Chennai");

		rabbitTemplate.convertAndSend("policy.customer.created.queue", event);

		awaitCondition(() -> customerCacheRepository.findById(CUSTOMER_ID).isPresent());

		CustomerCache saved = customerCacheRepository.findById(CUSTOMER_ID).orElseThrow();

		assertThat(saved.getCustomerNumber()).isEqualTo("CUS-IT-987651");
		assertThat(saved.getFirstName()).isEqualTo("Integration");
		assertThat(saved.getLastName()).isEqualTo("Created");
		assertThat(saved.getEmail()).isEqualTo("created.integration@example.com");
		assertThat(saved.getPhone()).isEqualTo("9000000001");
		assertThat(saved.getAddress()).isEqualTo("Chennai");
	}

	@Test
	void shouldConsumeCustomerUpdatedEventAndUpdateExistingCustomer() {
		CustomerCache existing = new CustomerCache();

		existing.setId(CUSTOMER_ID + 1);
		existing.setCustomerNumber("CUS-IT-OLD");
		existing.setFirstName("Old");
		existing.setLastName("Name");
		existing.setEmail("old@example.com");
		existing.setPhone("9000000002");
		existing.setAddress("Old Address");

		customerCacheRepository.saveAndFlush(existing);

		CustomerUpdatedEvent event = new CustomerUpdatedEvent();

		event.setEventId(UUID.randomUUID());
		event.setEventType("CUSTOMER_UPDATED");
		event.setSource("customer-service");
		event.setTimestamp(LocalDateTime.now());
		event.setCorrelationId(UUID.randomUUID().toString());

		event.setCustomerId(CUSTOMER_ID + 1);
		event.setCustomerNumber("CUS-IT-UPDATED");
		event.setFirstName("Updated");
		event.setLastName("Customer");
		event.setEmail("updated.integration@example.com");
		event.setPhone("9000000003");
		event.setAddress("New Address");

		rabbitTemplate.convertAndSend("policy.customer.updated.queue", event);

		awaitCondition(() -> customerCacheRepository.findById(CUSTOMER_ID + 1)
				.map(customer -> "CUS-IT-UPDATED".equals(customer.getCustomerNumber())).orElse(false));

		CustomerCache updated = customerCacheRepository.findById(CUSTOMER_ID + 1).orElseThrow();

		assertThat(updated.getCustomerNumber()).isEqualTo("CUS-IT-UPDATED");
		assertThat(updated.getFirstName()).isEqualTo("Updated");
		assertThat(updated.getLastName()).isEqualTo("Customer");
		assertThat(updated.getEmail()).isEqualTo("updated.integration@example.com");
		assertThat(updated.getPhone()).isEqualTo("9000000003");
		assertThat(updated.getAddress()).isEqualTo("New Address");
	}

	@Test
	void shouldCreateCustomerWhenUpdatedEventArrivesForUnknownCustomer() {
		CustomerUpdatedEvent event = new CustomerUpdatedEvent();

		event.setEventId(UUID.randomUUID());
		event.setEventType("CUSTOMER_UPDATED");
		event.setSource("customer-service");
		event.setTimestamp(LocalDateTime.now());
		event.setCorrelationId(UUID.randomUUID().toString());

		event.setCustomerId(CUSTOMER_ID + 2);
		event.setCustomerNumber("CUS-IT-UPSERT");
		event.setFirstName("New");
		event.setLastName("Customer");
		event.setEmail("upsert.integration@example.com");
		event.setPhone("9000000004");
		event.setAddress("New Customer Address");

		rabbitTemplate.convertAndSend("policy.customer.updated.queue", event);

		awaitCondition(() -> customerCacheRepository.findById(CUSTOMER_ID + 2).isPresent());

		CustomerCache saved = customerCacheRepository.findById(CUSTOMER_ID + 2).orElseThrow();

		assertThat(saved.getCustomerNumber()).isEqualTo("CUS-IT-UPSERT");
		assertThat(saved.getFirstName()).isEqualTo("New");
		assertThat(saved.getLastName()).isEqualTo("Customer");
		assertThat(saved.getEmail()).isEqualTo("upsert.integration@example.com");
	}

	@Test
	void shouldConsumeCustomerStatusChangedEvent() {
		CustomerStatusChangedEvent event = new CustomerStatusChangedEvent();

		event.setEventId(UUID.randomUUID());
		event.setEventType("CUSTOMER_STATUS_CHANGED");
		event.setSource("customer-service");
		event.setTimestamp(LocalDateTime.now());
		event.setCorrelationId(UUID.randomUUID().toString());

		event.setCustomerId(CUSTOMER_ID);
		event.setCustomerNumber("CUS-IT-STATUS");
		event.setEmail("status.integration@example.com");
		event.setOldStatus("ACTIVE");
		event.setNewStatus("INACTIVE");

		rabbitTemplate.convertAndSend("policy.customer.status.queue", event);

		// The current handler only logs the event.
		// Verify consumption through the listener's successful processing
		// and the absence of a new customer-cache entry.
		awaitCondition(() -> rabbitTemplate.execute(channel -> {
			return channel.queueDeclarePassive("policy.customer.status.queue").getMessageCount() == 0;
		}));

		assertThat(customerCacheRepository.findById(CUSTOMER_ID)).isEmpty();

	}

	private void awaitCondition(BooleanSupplier condition) {
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);

		while (System.nanoTime() < deadline) {
			if (condition.getAsBoolean()) {
				return;
			}

			try {
				Thread.sleep(100);
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
				throw new AssertionError("Interrupted while waiting for RabbitMQ consumer", exception);
			}
		}

		assertThat(condition.getAsBoolean()).as("Expected the RabbitMQ consumer to process the event within 10 seconds")
				.isTrue();
	}

}
