package com.icms.policy.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    private static final Logger logger =
            LoggerFactory.getLogger(RabbitMQConfig.class);

    /*
     * ==============================
     * POLICY EVENTS - PUBLISHING
     * ==============================
     */

    public static final String POLICY_EXCHANGE =
            "policy.exchange";

    public static final String POLICY_CREATED_ROUTING_KEY =
            "policy.created";

    public static final String POLICY_UPDATED_ROUTING_KEY =
            "policy.updated";

    public static final String POLICY_STATUS_ROUTING_KEY =
            "policy.status";
    
    public static final String POLICY_UPDATE_REQUESTED_ROUTING_KEY =
            "policy.update.requested";


    /*
     * ==============================
     * CUSTOMER EVENTS - CONSUMING
     * ==============================
     */

    public static final String CUSTOMER_EXCHANGE =
            "customer.exchange";

    public static final String CUSTOMER_CREATED_ROUTING_KEY =
            "customer.created";

    public static final String CUSTOMER_UPDATED_ROUTING_KEY =
            "customer.updated";

    public static final String CUSTOMER_STATUS_ROUTING_KEY =
            "customer.status";


    public static final String POLICY_CUSTOMER_CREATED_QUEUE =
            "policy.customer.created.queue";

    public static final String POLICY_CUSTOMER_UPDATED_QUEUE =
            "policy.customer.updated.queue";

    public static final String POLICY_CUSTOMER_STATUS_QUEUE =
            "policy.customer.status.queue";


    /*
     * ==============================
     * POLICY EXCHANGE
     * ==============================
     */

    @Bean
    public TopicExchange policyExchange() {

        return new TopicExchange(
                POLICY_EXCHANGE
        );
    }


    /*
     * ==============================
     * CUSTOMER EXCHANGE
     * ==============================
     */

    @Bean
    public TopicExchange customerExchange() {

        return new TopicExchange(
                CUSTOMER_EXCHANGE
        );
    }


    /*
     * ==============================
     * CUSTOMER CREATED QUEUE
     * ==============================
     */

    @Bean
    public Queue policyCustomerCreatedQueue() {

        return new Queue(
                POLICY_CUSTOMER_CREATED_QUEUE,
                true
        );
    }

    @Bean
    public Binding policyCustomerCreatedBinding() {

        return BindingBuilder
                .bind(policyCustomerCreatedQueue())
                .to(customerExchange())
                .with(CUSTOMER_CREATED_ROUTING_KEY);
    }


    /*
     * ==============================
     * CUSTOMER UPDATED QUEUE
     * ==============================
     */

    @Bean
    public Queue policyCustomerUpdatedQueue() {

        return new Queue(
                POLICY_CUSTOMER_UPDATED_QUEUE,
                true
        );
    }

    @Bean
    public Binding policyCustomerUpdatedBinding() {

        return BindingBuilder
                .bind(policyCustomerUpdatedQueue())
                .to(customerExchange())
                .with(CUSTOMER_UPDATED_ROUTING_KEY);
    }


    /*
     * ==============================
     * CUSTOMER STATUS QUEUE
     * ==============================
     */

    @Bean
    public Queue policyCustomerStatusQueue() {

        return new Queue(
                POLICY_CUSTOMER_STATUS_QUEUE,
                true
        );
    }

    @Bean
    public Binding policyCustomerStatusBinding() {

        return BindingBuilder
                .bind(policyCustomerStatusQueue())
                .to(customerExchange())
                .with(CUSTOMER_STATUS_ROUTING_KEY);
    }


    /*
     * ==============================
     * JSON MESSAGE CONVERTER
     * ==============================
     */

    @Bean
    public JacksonJsonMessageConverter jacksonJsonMessageConverter() {

        return new JacksonJsonMessageConverter();
    }


    /*
     * ==============================
     * RABBIT TEMPLATE
     * ==============================
     */

    @Bean
    public RabbitTemplate rabbitTemplate(
            ConnectionFactory connectionFactory,
            JacksonJsonMessageConverter messageConverter
    ) {

        RabbitTemplate rabbitTemplate =
                new RabbitTemplate(connectionFactory);

        rabbitTemplate.setMessageConverter(
                messageConverter
        );

        rabbitTemplate.setConfirmCallback(
                (correlationData, ack, cause) -> {

                    if (correlationData == null) {
                        return;
                    }

                    if (ack) {

                        logger.info(
                                "RabbitMQ event {} published successfully",
                                correlationData.getId()
                        );

                    } else {

                        logger.error(
                                "RabbitMQ event {} publish failed. Cause: {}",
                                correlationData.getId(),
                                cause
                        );
                    }
                }
        );

        rabbitTemplate.setReturnsCallback(
                returned -> {

                    logger.error(
                            "RabbitMQ message returned. " +
                            "Exchange: {}, RoutingKey: {}, " +
                            "ReplyCode: {}, ReplyText: {}",
                            returned.getExchange(),
                            returned.getRoutingKey(),
                            returned.getReplyCode(),
                            returned.getReplyText()
                    );
                }
        );

        return rabbitTemplate;
    }
}