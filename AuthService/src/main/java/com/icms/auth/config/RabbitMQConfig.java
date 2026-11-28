package com.icms.auth.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJavaTypeMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit
public class RabbitMQConfig {

    public static final String CUSTOMER_EXCHANGE = "customer.exchange";
    public static final String AUTH_CUSTOMER_QUEUE = "auth.customer.queue";

    public static final String CUSTOMER_CREATED_ROUTING_KEY =
            "customer.created";

    @Bean
    public TopicExchange customerExchange() {
        return new TopicExchange(CUSTOMER_EXCHANGE);
    }

    @Bean
    public Queue authCustomerQueue() {
        return new Queue(AUTH_CUSTOMER_QUEUE, true);
    }

    @Bean
    public Binding customerCreatedBinding(
            Queue authCustomerQueue,
            TopicExchange customerExchange) {

        return BindingBuilder
                .bind(authCustomerQueue)
                .to(customerExchange)
                .with(CUSTOMER_CREATED_ROUTING_KEY);
    }

    @Bean
    JacksonJsonMessageConverter jackson2JsonMessageConverter() {

        JacksonJsonMessageConverter converter =
                new JacksonJsonMessageConverter();

        DefaultJacksonJavaTypeMapper typeMapper =
                new DefaultJacksonJavaTypeMapper();

        typeMapper.setTypePrecedence(
                JacksonJavaTypeMapper.TypePrecedence.INFERRED
        );

        converter.setJavaTypeMapper(typeMapper);

        return converter;
    }
}