package com.icms.notification.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

@Configuration
public class RabbitMQConfig {

    public static final String CUSTOMER_EXCHANGE =
            "customer.exchange";

    public static final String POLICY_EXCHANGE =
            "policy.exchange";

    public static final String CLAIM_EXCHANGE =
            "claim.exchange";

    public static final String NOTIFICATION_EXCHANGE =
            "notification.exchange";

    // -------------------------
    // Customer routing keys
    // -------------------------

    public static final String CUSTOMER_CREATED =
            "customer.created";

    public static final String CUSTOMER_UPDATED =
            "customer.updated";

    public static final String CUSTOMER_STATUS =
            "customer.status";

    // -------------------------
    // Policy routing keys
    // -------------------------

    public static final String POLICY_CREATED =
            "policy.created";

    public static final String POLICY_UPDATED =
            "policy.updated";

    public static final String POLICY_STATUS =
            "policy.status";
    
    public static final String POLICY_UPDATE_REQUESTED =
            "policy.update.requested";

    // -------------------------
    // Claim routing keys
    // -------------------------

    public static final String CLAIM_CREATED =
            "claim.created";

    public static final String CLAIM_UPDATED =
            "claim.updated";

    public static final String CLAIM_STATUS =
            "claim.status";

    // -------------------------
    // Exchanges
    // -------------------------

    @Bean
    TopicExchange customerExchange() {
        return new TopicExchange(CUSTOMER_EXCHANGE);
    }

    @Bean
    TopicExchange policyExchange() {
        return new TopicExchange(POLICY_EXCHANGE);
    }

    @Bean
    TopicExchange claimExchange() {
        return new TopicExchange(CLAIM_EXCHANGE);
    }

    @Bean
	public TopicExchange notificationExchange() {
        return new TopicExchange(NOTIFICATION_EXCHANGE);
    }

    // -------------------------
    // Customer queues
    // -------------------------

    @Bean
    Queue notificationCustomerCreatedQueue() {
        return new Queue(
                "notification.customer.created.queue"
        );
    }

    @Bean
    Queue notificationCustomerUpdatedQueue() {
        return new Queue(
                "notification.customer.updated.queue"
        );
    }

    @Bean
    Queue notificationCustomerStatusQueue() {
        return new Queue(
                "notification.customer.status.queue"
        );
    }

    
    // -------------------------
    // Customer bindings
    // -------------------------

    @Bean
    Binding customerCreatedBinding() {
        return BindingBuilder
                .bind(notificationCustomerCreatedQueue())
                .to(customerExchange())
                .with(CUSTOMER_CREATED);
    }

    @Bean
    Binding customerUpdatedBinding() {
        return BindingBuilder
                .bind(notificationCustomerUpdatedQueue())
                .to(customerExchange())
                .with(CUSTOMER_UPDATED);
    }

    @Bean
    Binding customerStatusBinding() {
        return BindingBuilder
                .bind(notificationCustomerStatusQueue())
                .to(customerExchange())
                .with(CUSTOMER_STATUS);
    }

    // -------------------------
    // Policy queues
    // -------------------------

    @Bean
    Queue notificationPolicyCreatedQueue() {
        return new Queue(
                "notification.policy.created.queue"
        );
    }

    @Bean
    Queue notificationPolicyUpdateRequestedQueue() {
        return new Queue(
                "notification.policy.updated.requested.queue"
        );
    }
    
    @Bean
    Queue notificationPolicyUpdatedQueue() {
        return new Queue(
                "notification.policy.updated.queue"
        );
    }

    @Bean
    Queue notificationPolicyStatusQueue() {
        return new Queue(
                "notification.policy.status.queue"
        );
    }

    // -------------------------
    // Policy bindings
    // -------------------------

    @Bean
    Binding policyCreatedBinding() {
        return BindingBuilder
                .bind(notificationPolicyCreatedQueue())
                .to(policyExchange())
                .with(POLICY_CREATED);
    }

    @Bean
    Binding policyUpdatedBinding() {
        return BindingBuilder
                .bind(notificationPolicyUpdatedQueue())
                .to(policyExchange())
                .with(POLICY_UPDATED);
    }
    
    @Bean
    Binding policyUpdateRequestedBinding() {
        return BindingBuilder
                .bind(notificationPolicyUpdateRequestedQueue())
                .to(policyExchange())
                .with(POLICY_UPDATE_REQUESTED);
    }
    
    @Bean
    Binding policyStatusBinding() {
        return BindingBuilder
                .bind(notificationPolicyStatusQueue())
                .to(policyExchange())
                .with(POLICY_STATUS);
    }

    // -------------------------
    // Claim queues
    // -------------------------

    @Bean
    Queue notificationClaimCreatedQueue() {
        return new Queue(
                "notification.claim.created.queue"
        );
    }

    @Bean
    Queue notificationClaimUpdatedQueue() {
        return new Queue(
                "notification.claim.updated.queue"
        );
    }

    @Bean
    Queue notificationClaimStatusQueue() {
        return new Queue(
                "notification.claim.status.queue"
        );
    }

    // -------------------------
    // Claim bindings
    // -------------------------

    @Bean
    Binding claimCreatedBinding() {
        return BindingBuilder
                .bind(notificationClaimCreatedQueue())
                .to(claimExchange())
                .with(CLAIM_CREATED);
    }

    @Bean
    Binding claimUpdatedBinding() {
        return BindingBuilder
                .bind(notificationClaimUpdatedQueue())
                .to(claimExchange())
                .with(CLAIM_UPDATED);
    }

    @Bean
    Binding claimStatusBinding() {
        return BindingBuilder
                .bind(notificationClaimStatusQueue())
                .to(claimExchange())
                .with(CLAIM_STATUS);
    }

    // -------------------------
    // JSON converter
    // -------------------------

    @Bean
    JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

}