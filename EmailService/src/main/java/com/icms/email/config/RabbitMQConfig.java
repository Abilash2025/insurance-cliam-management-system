package com.icms.email.config;

import java.util.HashMap;
import java.util.Map;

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

    public static final String NOTIFICATION_EXCHANGE =
            "notification.exchange";

    public static final String NOTIFICATION_EMAIL_ROUTING_KEY =
            "notification.email";

    public static final String EMAIL_QUEUE =
            "email.notification.queue";

    public static final String EMAIL_DLX =
            "email.dlx";

    public static final String EMAIL_DLQ =
            "email.notification.dlq";

    public static final String EMAIL_DLQ_ROUTING_KEY =
            "email.notification.dlq";

    @Bean
    TopicExchange notificationExchange() {
        return new TopicExchange(
                NOTIFICATION_EXCHANGE
        );
    }

    @Bean
    TopicExchange emailDlx() {
        return new TopicExchange(
                EMAIL_DLX
        );
    }

    @Bean
    Queue emailQueue() {

        Map<String, Object> arguments =
                new HashMap<>();

        arguments.put(
                "x-dead-letter-exchange",
                EMAIL_DLX
        );

        arguments.put(
                "x-dead-letter-routing-key",
                EMAIL_DLQ_ROUTING_KEY
        );

        return new Queue(
                EMAIL_QUEUE,
                true,
                false,
                false,
                arguments
        );
    }

    @Bean
    Queue emailDeadLetterQueue() {

        return new Queue(
                EMAIL_DLQ,
                true
        );
    }

    @Bean
    Binding emailBinding(
            Queue emailQueue,
            TopicExchange notificationExchange
    ) {

        return BindingBuilder
                .bind(emailQueue)
                .to(notificationExchange)
                .with(
                        NOTIFICATION_EMAIL_ROUTING_KEY
                );
    }

    @Bean
    Binding emailDeadLetterBinding(
            Queue emailDeadLetterQueue,
            TopicExchange emailDlx
    ) {

        return BindingBuilder
                .bind(emailDeadLetterQueue)
                .to(emailDlx)
                .with(
                        EMAIL_DLQ_ROUTING_KEY
                );
    }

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
                new RabbitTemplate(
                        connectionFactory
                );

        rabbitTemplate.setMessageConverter(
                messageConverter
        );

        return rabbitTemplate;
    }
}