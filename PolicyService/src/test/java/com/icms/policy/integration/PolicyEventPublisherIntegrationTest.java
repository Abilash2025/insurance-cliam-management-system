package com.icms.policy.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.icms.policy.config.RabbitMQConfig;
import com.icms.policy.entity.CustomerCache;
import com.icms.policy.entity.Policy;
import com.icms.policy.enums.PolicyStatus;
import com.icms.policy.event.PolicyCreatedEvent;
import com.icms.policy.event.PolicyEventPublisher;
import com.icms.policy.event.PolicyStatusChangedEvent;
import com.icms.policy.event.PolicyUpdateRequestedEvent;
import com.icms.policy.event.PolicyUpdatedEvent;

@SpringBootTest
@ActiveProfiles("test")
class PolicyEventPublisherIntegrationTest {

	@Autowired
	private RabbitTemplate rabbitTemplate;

	@Autowired
	private RabbitAdmin rabbitAdmin;

	@Autowired
	private PolicyEventPublisher policyEventPublisher;

	private String testQueueName;

	@BeforeEach
	void setUp() {
		testQueueName = "test.policy.events." + UUID.randomUUID();

		Queue testQueue = new Queue(testQueueName, false, true, true);

		TopicExchange exchange = new TopicExchange(RabbitMQConfig.POLICY_EXCHANGE, true, false);

		rabbitAdmin.declareExchange(exchange);
		rabbitAdmin.declareQueue(testQueue);

		rabbitAdmin.declareBinding(
				BindingBuilder.bind(testQueue).to(exchange).with(RabbitMQConfig.POLICY_CREATED_ROUTING_KEY));
	}

	@AfterEach
	void tearDown() {
		if (testQueueName != null) {
			rabbitAdmin.deleteQueue(testQueueName);
		}
	}

	@Test
	void shouldPublishPolicyCreatedEventToRabbitMQ() {
		Policy policy = new Policy();

		policy.setId(987654L);
		policy.setPolicyNumber("POL-RMQ-987654");
		policy.setCustomerId(987654L);
		policy.setPolicyType("HEALTH");
		policy.setPremiumAmount(new BigDecimal("5000.00"));
		policy.setCoverageAmount(new BigDecimal("500000.00"));
		policy.setStartDate(LocalDate.of(2026, 1, 1));
		policy.setEndDate(LocalDate.of(2027, 1, 1));
		policy.setStatus(PolicyStatus.ACTIVE);

		CustomerCache customer = new CustomerCache();

		customer.setId(987654L);
		customer.setCustomerNumber("CUS-RMQ-987654");
		customer.setFirstName("Integration");
		customer.setLastName("Test");
		customer.setEmail("rabbitmq.integration@example.com");
		customer.setPhone("9876543210");
		customer.setAddress("Chennai");

		policyEventPublisher.publishPolicyCreated(policy, customer);

		Message message = rabbitTemplate.receive(testQueueName, Duration.ofSeconds(10).toMillis());

		assertThat(message).as("PolicyCreatedEvent should reach the bound queue").isNotNull();

		JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();

		DefaultJacksonJavaTypeMapper typeMapper = new DefaultJacksonJavaTypeMapper();

		typeMapper.setTrustedPackages("com.icms.policy.event");
		converter.setJavaTypeMapper(typeMapper);

		Object payload = converter.fromMessage(message);

		assertThat(payload).isInstanceOf(PolicyCreatedEvent.class);

		PolicyCreatedEvent event = (PolicyCreatedEvent) payload;

		assertThat(event.getEventId()).isNotNull();
		assertThat(event.getEventType()).isEqualTo("POLICY_CREATED");
		assertThat(event.getSource()).isEqualTo("policy-service");
		assertThat(event.getTimestamp()).isNotNull();

		assertThat(event.getPolicyId()).isEqualTo(987654L);
		assertThat(event.getPolicyNumber()).isEqualTo("POL-RMQ-987654");
		assertThat(event.getCustomerId()).isEqualTo(987654L);
		assertThat(event.getCustomerNumber()).isEqualTo("CUS-RMQ-987654");
		assertThat(event.getCustomerEmail()).isEqualTo("rabbitmq.integration@example.com");
		assertThat(event.getCustomerName()).isEqualTo("Integration Test");

		assertThat(event.getPolicyType()).isEqualTo("HEALTH");
		assertThat(event.getPremiumAmount()).isEqualByComparingTo("5000.00");
		assertThat(event.getCoverageAmount()).isEqualByComparingTo("500000.00");
		assertThat(event.getStartDate()).isEqualTo(LocalDate.of(2026, 1, 1));
		assertThat(event.getEndDate()).isEqualTo(LocalDate.of(2027, 1, 1));
		assertThat(event.getStatus()).isEqualTo("ACTIVE");
	}
	
	@Test
	void shouldPublishPolicyUpdatedEventToRabbitMQ() {
	    String queueName = testQueueName;

	    rabbitAdmin.declareBinding(
	            BindingBuilder.bind(
	                    new Queue(queueName, false, true, true))
	                    .to(new TopicExchange(
	                            RabbitMQConfig.POLICY_EXCHANGE, true, false))
	                    .with(RabbitMQConfig.POLICY_UPDATED_ROUTING_KEY)
	    );

	    policyEventPublisher.publishPolicyUpdated(
	            createTestPolicy(),
	            createTestCustomer()
	    );

	    Message message = rabbitTemplate.receive(
	            queueName,
	            Duration.ofSeconds(10).toMillis()
	    );

	    assertThat(message).isNotNull();

	    JacksonJsonMessageConverter converter =
	            new JacksonJsonMessageConverter();

	    DefaultJacksonJavaTypeMapper typeMapper =
	            new DefaultJacksonJavaTypeMapper();
	    typeMapper.setTrustedPackages("com.icms.policy.event");
	    converter.setJavaTypeMapper(typeMapper);

	    Object payload = converter.fromMessage(message);

	    assertThat(payload).isInstanceOf(PolicyUpdatedEvent.class);

	    PolicyUpdatedEvent event = (PolicyUpdatedEvent) payload;

	    assertThat(event.getEventType()).isEqualTo("POLICY_UPDATED");
	    assertThat(event.getPolicyNumber()).isEqualTo("POL-RMQ-987655");
	    assertThat(event.getCustomerId()).isEqualTo(987655L);
	    assertThat(event.getPolicyType()).isEqualTo("HEALTH");
	    assertThat(event.getStatus()).isEqualTo("ACTIVE");
	}
	
	@Test
	void shouldPublishPolicyStatusChangedEventToRabbitMQ() {
	    String queueName = testQueueName;

	    rabbitAdmin.declareBinding(
	            BindingBuilder.bind(
	                    new Queue(queueName, false, true, true))
	                    .to(new TopicExchange(
	                            RabbitMQConfig.POLICY_EXCHANGE, true, false))
	                    .with(RabbitMQConfig.POLICY_STATUS_ROUTING_KEY)
	    );

	    Policy policy = createTestPolicy();
	    policy.setStatus(PolicyStatus.ACTIVE);

	    policyEventPublisher.publishPolicyStatusChanged(
	            policy,
	            createTestCustomer(),
	            PolicyStatus.INACTIVE
	    );

	    Message message = rabbitTemplate.receive(
	            queueName,
	            Duration.ofSeconds(10).toMillis()
	    );

	    assertThat(message).isNotNull();

	    JacksonJsonMessageConverter converter =
	            new JacksonJsonMessageConverter();

	    DefaultJacksonJavaTypeMapper typeMapper =
	            new DefaultJacksonJavaTypeMapper();
	    typeMapper.setTrustedPackages("com.icms.policy.event");
	    converter.setJavaTypeMapper(typeMapper);

	    Object payload = converter.fromMessage(message);

	    assertThat(payload).isInstanceOf(PolicyStatusChangedEvent.class);

	    PolicyStatusChangedEvent event = (PolicyStatusChangedEvent) payload;

	    assertThat(event.getEventType()).isEqualTo("POLICY_STATUS_CHANGED");
	    assertThat(event.getPolicyNumber()).isEqualTo("POL-RMQ-987655");
	    assertThat(event.getCustomerId()).isEqualTo(987655L);
	    assertThat(event.getOldStatus()).isEqualTo("INACTIVE");
	    assertThat(event.getNewStatus()).isEqualTo("ACTIVE");
	}
	
	@Test
	void shouldPublishPolicyUpdateRequestedEventToRabbitMQ() {
	    String queueName = testQueueName;

	    rabbitAdmin.declareBinding(
	            BindingBuilder.bind(
	                    new Queue(queueName, false, true, true))
	                    .to(new TopicExchange(
	                            RabbitMQConfig.POLICY_EXCHANGE, true, false))
	                    .with(RabbitMQConfig.POLICY_UPDATE_REQUESTED_ROUTING_KEY)
	    );

	    Policy policy = createTestPolicy();

	    policy.setPendingPolicyType("LIFE");
	    policy.setPendingPremiumAmount(new BigDecimal("7000.00"));
	    policy.setPendingCoverageAmount(new BigDecimal("700000.00"));
	    policy.setPendingStartDate(LocalDate.of(2027, 1, 1));
	    policy.setPendingEndDate(LocalDate.of(2028, 1, 1));

	    policyEventPublisher.publishPolicyUpdateRequested(
	            policy,
	            createTestCustomer()
	    );

	    Message message = rabbitTemplate.receive(
	            queueName,
	            Duration.ofSeconds(10).toMillis()
	    );

	    assertThat(message).isNotNull();

	    JacksonJsonMessageConverter converter =
	            new JacksonJsonMessageConverter();

	    DefaultJacksonJavaTypeMapper typeMapper =
	            new DefaultJacksonJavaTypeMapper();
	    typeMapper.setTrustedPackages("com.icms.policy.event");
	    converter.setJavaTypeMapper(typeMapper);

	    Object payload = converter.fromMessage(message);

	    assertThat(payload).isInstanceOf(PolicyUpdateRequestedEvent.class);

	    PolicyUpdateRequestedEvent event =
	            (PolicyUpdateRequestedEvent) payload;

	    assertThat(event.getEventType()).isEqualTo("POLICY_UPDATE_REQUESTED");
	    assertThat(event.getPolicyNumber()).isEqualTo("POL-RMQ-987655");
	    assertThat(event.getCustomerId()).isEqualTo(987655L);
	    assertThat(event.getPolicyType()).isEqualTo("LIFE");
	    assertThat(event.getPremiumAmount())
	            .isEqualByComparingTo("7000.00");
	    assertThat(event.getCoverageAmount())
	            .isEqualByComparingTo("700000.00");
	}
	private Policy createTestPolicy() {
	    Policy policy = new Policy();

	    policy.setId(987655L);
	    policy.setPolicyNumber("POL-RMQ-987655");
	    policy.setCustomerId(987655L);
	    policy.setPolicyType("HEALTH");
	    policy.setPremiumAmount(new BigDecimal("6000.00"));
	    policy.setCoverageAmount(new BigDecimal("600000.00"));
	    policy.setStartDate(LocalDate.of(2026, 1, 1));
	    policy.setEndDate(LocalDate.of(2027, 1, 1));
	    policy.setStatus(PolicyStatus.ACTIVE);

	    return policy;
	}

	private CustomerCache createTestCustomer() {
	    CustomerCache customer = new CustomerCache();

	    customer.setId(987655L);
	    customer.setCustomerNumber("CUS-RMQ-987655");
	    customer.setFirstName("Integration");
	    customer.setLastName("Test");
	    customer.setEmail("rabbitmq.integration@example.com");

	    return customer;
	}

}
