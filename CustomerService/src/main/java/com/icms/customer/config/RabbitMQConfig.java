package com.icms.customer.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

	public static final String CUSTOMER_EXCHANGE = "customer.exchange";

	public static final String CUSTOMER_CREATED_ROUTING_KEY = "customer.created";

	public static final String CUSTOMER_STATUS_ROUTING_KEY = "customer.status";

	public static final String CUSTOMER_UPDATED_ROUTING_KEY = "customer.updated";

	private final Logger logger = LoggerFactory.getLogger(RabbitMQConfig.class);

	@Bean
	RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {

		RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);

		rabbitTemplate.setMessageConverter(jacksonJsonMessageConverter());

		rabbitTemplate.setConfirmCallback((correlationData, ack, cause) -> {
			if (ack) {
				logger.info(
						"RabbitMQ message published successfully. " + 
						"Event ID: {}",
						correlationData != null ? correlationData.getId() : "unknown");
			} else {
				logger.error(
						"RabbitMQ message publish failed. " + 
						"Event ID: {}, Cause: {}",
						correlationData != null ? correlationData.getId() : "unknown", cause);
			}
		});

		rabbitTemplate.setReturnsCallback(returned -> {
			logger.info(String.valueOf(returned.getMessage()));
			logger.info(String.valueOf(returned.getReplyCode()));
			logger.info(returned.getReplyText());
			logger.info(returned.getExchange());
			logger.info(returned.getRoutingKey());
		});

		return rabbitTemplate;
	}

	@Bean
	TopicExchange customerExchange() {
		return new TopicExchange(CUSTOMER_EXCHANGE);
	}

	public JacksonJsonMessageConverter jacksonJsonMessageConverter() {
		return new JacksonJsonMessageConverter();
	}

}
