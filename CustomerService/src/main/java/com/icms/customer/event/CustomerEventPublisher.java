package com.icms.customer.event;

import java.time.LocalDateTime;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.icms.customer.config.CorrelationIdUtil;
import com.icms.customer.config.RabbitMQConfig;
import com.icms.customer.entity.Customer;
import com.icms.customer.enums.CustomerStatus;

@Component
public class CustomerEventPublisher {

	private final RabbitTemplate rabbitTemplate;

	private static final Logger logger = LoggerFactory.getLogger(CustomerEventPublisher.class);

	public CustomerEventPublisher(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}

	public void publishCustomerCreated(Customer customer) {

		CustomerCreatedEvent event = new CustomerCreatedEvent();

		event.setEventId(UUID.randomUUID());
		event.setEventType("CUSTOMER_CREATED");
		event.setSource("customer-service");
		event.setTimestamp(LocalDateTime.now());
		event.setCorrelationId(CorrelationIdUtil.getCorrelationId());

		event.setCustomerId(customer.getId());
		event.setCustomerNumber(customer.getCustomerNumber());
		event.setFirstName(customer.getFirstName());
		event.setLastName(customer.getLastName());
		event.setEmail(customer.getEmail());
		event.setPhone(customer.getPhone());
		event.setAddress(customer.getAddress());
		
		logger.info(
				"Publishing CustomerCreatedEvent. " 
				+ "Event ID: {}, Customer ID: {}, Correlation ID: {}",
				event.getEventId(), event.getCustomerId(), event.getCorrelationId());

		rabbitTemplate.convertAndSend(RabbitMQConfig.CUSTOMER_EXCHANGE, RabbitMQConfig.CUSTOMER_CREATED_ROUTING_KEY,
				event, new CorrelationData(event.getEventId().toString()));

	}

	public void publishCustomerUpdated(Customer customer) {

		CustomerUpdatedEvent event = new CustomerUpdatedEvent();
		event.setEventId(UUID.randomUUID());
		event.setEventType("CUSTOMER_UPDATED");
		event.setSource("customer-service");
		event.setTimestamp(LocalDateTime.now());
		event.setCorrelationId(CorrelationIdUtil.getCorrelationId());

		event.setCustomerId(customer.getId());
		event.setCustomerNumber(customer.getCustomerNumber());
		event.setFirstName(customer.getFirstName());
		event.setLastName(customer.getLastName());
		event.setEmail(customer.getEmail());
		event.setPhone(customer.getPhone());
		event.setAddress(customer.getAddress());
		
		logger.info(
				"Publishing CustomerUpdatedEvent. " 
				+ "Event ID: {}, Customer ID: {}, Correlation ID: {}",
				event.getEventId(), event.getCustomerId(), event.getCorrelationId());
		
		rabbitTemplate.convertAndSend(RabbitMQConfig.CUSTOMER_EXCHANGE, RabbitMQConfig.CUSTOMER_UPDATED_ROUTING_KEY,
				event, new CorrelationData(event.getEventId().toString()));
	}

	public void publishCustomerStatusChanged(Customer customer, CustomerStatus oldStatus) {

		CustomerStatusChangedEvent event = new CustomerStatusChangedEvent();

		event.setEventId(UUID.randomUUID());
		event.setEventType("CUSTOMER_STATUS_CHANGED");
		event.setSource("customer-service");
		event.setTimestamp(LocalDateTime.now());
		event.setCorrelationId(CorrelationIdUtil.getCorrelationId());

		event.setCustomerId(customer.getId());
		event.setCustomerNumber(customer.getCustomerNumber());
		event.setEmail(customer.getEmail());
		event.setOldStatus(oldStatus.toString());
		event.setNewStatus(customer.getStatus().toString());
		
		logger.info(
				"Publishing CustomerStatusChangedEvent. " 
				+ "Event ID: {}, Customer ID: {}, Correlation ID: {}",
				event.getEventId(), event.getCustomerId(), event.getCorrelationId());

		rabbitTemplate.convertAndSend(RabbitMQConfig.CUSTOMER_EXCHANGE, RabbitMQConfig.CUSTOMER_STATUS_ROUTING_KEY,
				event, new CorrelationData(event.getEventId().toString()));
	}
}
