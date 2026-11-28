
package com.icms.customer.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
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

import com.icms.customer.config.RabbitMQConfig;
import com.icms.customer.entity.Customer;
import com.icms.customer.enums.CustomerStatus;
import com.icms.customer.event.CustomerCreatedEvent;
import com.icms.customer.event.CustomerEventPublisher;
import com.icms.customer.event.CustomerStatusChangedEvent;
import com.icms.customer.event.CustomerUpdatedEvent;

@SpringBootTest
@ActiveProfiles("test")
class CustomerEventPublisherRabbitMQIntegrationTest {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RabbitAdmin rabbitAdmin;

    @Autowired
    private CustomerEventPublisher customerEventPublisher;

    private String testQueueName;

    @BeforeEach
    void setUp() {
        testQueueName = "test.customer.events." + UUID.randomUUID();

        Queue testQueue = new Queue(testQueueName, false, true, true);

        TopicExchange exchange = new TopicExchange(
                RabbitMQConfig.CUSTOMER_EXCHANGE,
                true,
                false
        );

        rabbitAdmin.declareExchange(exchange);
        rabbitAdmin.declareQueue(testQueue);

        // Bind the test queue to all customer event routing keys
        rabbitAdmin.declareBinding(
                BindingBuilder.bind(testQueue)
                        .to(exchange)
                        .with(RabbitMQConfig.CUSTOMER_CREATED_ROUTING_KEY)
        );

        rabbitAdmin.declareBinding(
                BindingBuilder.bind(testQueue)
                        .to(exchange)
                        .with(RabbitMQConfig.CUSTOMER_UPDATED_ROUTING_KEY)
        );

        rabbitAdmin.declareBinding(
                BindingBuilder.bind(testQueue)
                        .to(exchange)
                        .with(RabbitMQConfig.CUSTOMER_STATUS_ROUTING_KEY)
        );
    }

    @AfterEach
    void tearDown() {
        if (testQueueName != null) {
            rabbitAdmin.deleteQueue(testQueueName);
        }
    }

    @Test
    void shouldPublishCustomerCreatedEventToRabbitMQ() {
        Customer customer = new Customer();

        customer.setId(987654L);
        customer.setCustomerNumber("CUS-987654");
        customer.setFirstName("Integration");
        customer.setLastName("Test");
        customer.setEmail("rabbitmq.integration@example.com");
        customer.setPhone("9876543210");
        customer.setStatus(CustomerStatus.ACTIVE);

        customerEventPublisher.publishCustomerCreated(customer);

        Message message = rabbitTemplate.receive(
                testQueueName,
                Duration.ofSeconds(10).toMillis()
        );

        assertThat(message)
                .as("CustomerCreatedEvent should reach the bound queue")
                .isNotNull();

        JacksonJsonMessageConverter converter =
                new JacksonJsonMessageConverter();

        DefaultJacksonJavaTypeMapper typeMapper =
                new DefaultJacksonJavaTypeMapper();

        typeMapper.setTrustedPackages("com.icms.customer.event");

        converter.setJavaTypeMapper(typeMapper);

        Object payload = converter.fromMessage(message);

        assertThat(payload)
                .isInstanceOf(CustomerCreatedEvent.class);

        CustomerCreatedEvent event = (CustomerCreatedEvent) payload;

        assertThat(event.getEventId()).isNotNull();
        assertThat(event.getEventType()).isEqualTo("CUSTOMER_CREATED");
        assertThat(event.getSource()).isEqualTo("customer-service");
        assertThat(event.getTimestamp()).isNotNull();
        assertThat(event.getCustomerId()).isEqualTo(987654L);
        assertThat(event.getCustomerNumber()).isEqualTo("CUS-987654");
        assertThat(event.getFirstName()).isEqualTo("Integration");
        assertThat(event.getLastName()).isEqualTo("Test");
        assertThat(event.getEmail())
                .isEqualTo("rabbitmq.integration@example.com");
    }
    

    @Test
    void shouldPublishCustomerUpdatedEventToRabbitMQ() {
        Customer customer = new Customer();

        customer.setId(987655L);
        customer.setCustomerNumber("CUS-987655");
        customer.setFirstName("Updated");
        customer.setLastName("Customer");
        customer.setEmail("updated.customer@example.com");
        customer.setPhone("9876543211");
        customer.setStatus(CustomerStatus.ACTIVE);

        customerEventPublisher.publishCustomerUpdated(customer);

        Message message = rabbitTemplate.receive(
                testQueueName,
                Duration.ofSeconds(10).toMillis()
        );

        assertThat(message)
                .as("CustomerUpdatedEvent should reach the bound queue")
                .isNotNull();

        JacksonJsonMessageConverter converter =
                new JacksonJsonMessageConverter();

        DefaultJacksonJavaTypeMapper typeMapper =
                new DefaultJacksonJavaTypeMapper();

        typeMapper.setTrustedPackages("com.icms.customer.event");
        converter.setJavaTypeMapper(typeMapper);

        Object payload = converter.fromMessage(message);

        assertThat(payload)
                .isInstanceOf(CustomerUpdatedEvent.class);

        CustomerUpdatedEvent event = (CustomerUpdatedEvent) payload;

        assertThat(event.getEventId()).isNotNull();
        assertThat(event.getEventType()).isEqualTo("CUSTOMER_UPDATED");
        assertThat(event.getSource()).isEqualTo("customer-service");
        assertThat(event.getTimestamp()).isNotNull();
        assertThat(event.getCustomerId()).isEqualTo(987655L);
        assertThat(event.getCustomerNumber()).isEqualTo("CUS-987655");
        assertThat(event.getFirstName()).isEqualTo("Updated");
        assertThat(event.getLastName()).isEqualTo("Customer");
        assertThat(event.getEmail())
                .isEqualTo("updated.customer@example.com");
    }

    @Test
    void shouldPublishCustomerStatusChangedEventToRabbitMQ() {
        // Arrange
        Customer customer = new Customer();
        customer.setId(987656L);
        customer.setCustomerNumber("CUS-987656");
        customer.setFirstName("Status");
        customer.setLastName("Changed");
        customer.setEmail("status.changed@example.com");
        customer.setPhone("9876543212");
        customer.setStatus(CustomerStatus.INACTIVE);

        // Act
        customerEventPublisher.publishCustomerStatusChanged(
                customer,
                CustomerStatus.ACTIVE
        );

        // Assert
        Message message = rabbitTemplate.receive(
                testQueueName,
                Duration.ofSeconds(10).toMillis()
        );

        assertThat(message)
                .as("CustomerStatusChangedEvent should reach the bound queue")
                .isNotNull();

        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();

        DefaultJacksonJavaTypeMapper typeMapper =
                new DefaultJacksonJavaTypeMapper();

        typeMapper.setTrustedPackages("com.icms.customer.event");

        converter.setJavaTypeMapper(typeMapper);

        CustomerStatusChangedEvent event =
                (CustomerStatusChangedEvent) converter.fromMessage(message);

        assertThat(event).isNotNull();
        assertThat(event.getEventType()).isEqualTo("CUSTOMER_STATUS_CHANGED");
        assertThat(event.getSource()).isEqualTo("customer-service");
        assertThat(event.getCustomerId()).isEqualTo(987656L);
        assertThat(event.getCustomerNumber()).isEqualTo("CUS-987656");
        assertThat(event.getOldStatus()).isEqualTo("ACTIVE");
        assertThat(event.getNewStatus()).isEqualTo("INACTIVE");
        assertThat(event.getEventId()).isNotNull();
        assertThat(event.getTimestamp()).isNotNull();
    }

}

