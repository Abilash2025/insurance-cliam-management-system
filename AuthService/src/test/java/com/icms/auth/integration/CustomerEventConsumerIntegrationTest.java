
package com.icms.auth.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import com.icms.auth.config.RabbitMQConfig;
import com.icms.auth.entity.Role;
import com.icms.auth.entity.User;
import com.icms.auth.event.CustomerCreatedEvent;
import com.icms.auth.repository.UserRepository;

import org.awaitility.Awaitility;

@SpringBootTest(properties = {
        "spring.rabbitmq.listener.simple.auto-startup=true",
        "spring.rabbitmq.listener.direct.auto-startup=true"
})
@ActiveProfiles("test")
class CustomerEventConsumerIntegrationTest {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldConsumeCustomerCreatedEventAndPersistCustomerId() {
        String email = "rabbit-test-" + UUID.randomUUID() + "@example.com";
        Long customerId = Math.abs(UUID.randomUUID().getMostSignificantBits());

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash("integration-test-hash");
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);
        user.setCustomerId(null);

        User savedUser = userRepository.saveAndFlush(user);
        assertNotNull(savedUser.getId());

        CustomerCreatedEvent event = new CustomerCreatedEvent();
        event.setEmail(email);
        event.setCustomerId(customerId);

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.CUSTOMER_EXCHANGE,
                RabbitMQConfig.CUSTOMER_CREATED_ROUTING_KEY,
                event
        );

        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(200))
                .untilAsserted(() -> {
                    Long persistedCustomerId = jdbcTemplate.queryForObject(
                            "SELECT customer_id FROM users WHERE id = ?",
                            Long.class,
                            savedUser.getId()
                    );

                    assertNotNull(persistedCustomerId);
                    assertEquals(customerId, persistedCustomerId);
                });
    }
}
