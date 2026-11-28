package com.icms.claim.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // =========================
    // Claim publishing
    // =========================

    public static final String CLAIM_EXCHANGE = "claim.exchange";

    public static final String CLAIM_CREATED_ROUTING_KEY =
            "claim.created";

    public static final String CLAIM_UPDATED_ROUTING_KEY =
            "claim.updated";

    public static final String CLAIM_STATUS_ROUTING_KEY =
            "claim.status";


    // =========================
    // Customer exchange
    // =========================

    public static final String CUSTOMER_EXCHANGE =
            "customer.exchange";

    public static final String CUSTOMER_CREATED_ROUTING_KEY =
            "customer.created";

    public static final String CUSTOMER_UPDATED_ROUTING_KEY =
            "customer.updated";

    public static final String CUSTOMER_STATUS_ROUTING_KEY =
            "customer.status";


    // =========================
    // Policy exchange
    // =========================

    public static final String POLICY_EXCHANGE =
            "policy.exchange";

    public static final String POLICY_CREATED_ROUTING_KEY =
            "policy.created";

    public static final String POLICY_UPDATED_ROUTING_KEY =
            "policy.updated";

    public static final String POLICY_STATUS_ROUTING_KEY =
            "policy.status";


    // =========================
    // Exchanges
    // =========================

    @Bean
    TopicExchange claimExchange() {
        return new TopicExchange(CLAIM_EXCHANGE);
    }

    @Bean
    TopicExchange customerExchange() {
        return new TopicExchange(CUSTOMER_EXCHANGE);
    }

    @Bean
    TopicExchange policyExchange() {
        return new TopicExchange(POLICY_EXCHANGE);
    }


    // =========================
    // Customer queues
    // =========================

    @Bean
    Queue claimCustomerCreatedQueue() {
        return new Queue(
                "claim.customer.created.queue",
                true
        );
    }

    @Bean
    Queue claimCustomerUpdatedQueue() {
        return new Queue(
                "claim.customer.updated.queue",
                true
        );
    }

    @Bean
    Queue claimCustomerStatusQueue() {
        return new Queue(
                "claim.customer.status.queue",
                true
        );
    }


    // =========================
    // Policy queues
    // =========================

    @Bean
    Queue claimPolicyCreatedQueue() {
        return new Queue(
                "claim.policy.created.queue",
                true
        );
    }

    @Bean
    Queue claimPolicyUpdatedQueue() {
        return new Queue(
                "claim.policy.updated.queue",
                true
        );
    }

    @Bean
    Queue claimPolicyStatusQueue() {
        return new Queue(
                "claim.policy.status.queue",
                true
        );
    }


    // =========================
    // Customer bindings
    // =========================

    @Bean
    Binding claimCustomerCreatedBinding(
            Queue claimCustomerCreatedQueue,
            TopicExchange customerExchange
    ) {
        return BindingBuilder
                .bind(claimCustomerCreatedQueue)
                .to(customerExchange)
                .with(CUSTOMER_CREATED_ROUTING_KEY);
    }

    @Bean
    Binding claimCustomerUpdatedBinding(
            Queue claimCustomerUpdatedQueue,
            TopicExchange customerExchange
    ) {
        return BindingBuilder
                .bind(claimCustomerUpdatedQueue)
                .to(customerExchange)
                .with(CUSTOMER_UPDATED_ROUTING_KEY);
    }

    @Bean
    Binding claimCustomerStatusBinding(
            Queue claimCustomerStatusQueue,
            TopicExchange customerExchange
    ) {
        return BindingBuilder
                .bind(claimCustomerStatusQueue)
                .to(customerExchange)
                .with(CUSTOMER_STATUS_ROUTING_KEY);
    }


    // =========================
    // Policy bindings
    // =========================

    @Bean
    Binding claimPolicyCreatedBinding(
            Queue claimPolicyCreatedQueue,
            TopicExchange policyExchange
    ) {
        return BindingBuilder
                .bind(claimPolicyCreatedQueue)
                .to(policyExchange)
                .with(POLICY_CREATED_ROUTING_KEY);
    }

    @Bean
    Binding claimPolicyUpdatedBinding(
            Queue claimPolicyUpdatedQueue,
            TopicExchange policyExchange
    ) {
        return BindingBuilder
                .bind(claimPolicyUpdatedQueue)
                .to(policyExchange)
                .with(POLICY_UPDATED_ROUTING_KEY);
    }

    @Bean
    Binding claimPolicyStatusBinding(
            Queue claimPolicyStatusQueue,
            TopicExchange policyExchange
    ) {
        return BindingBuilder
                .bind(claimPolicyStatusQueue)
                .to(policyExchange)
                .with(POLICY_STATUS_ROUTING_KEY);
    }


    // =========================
    // JSON conversion
    // =========================

    @Bean
    MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    RabbitTemplate rabbitTemplate(
            ConnectionFactory connectionFactory,
            MessageConverter messageConverter
    ) {

        RabbitTemplate rabbitTemplate =
                new RabbitTemplate(connectionFactory);

        rabbitTemplate.setMessageConverter(messageConverter);

        return rabbitTemplate;
    }
}