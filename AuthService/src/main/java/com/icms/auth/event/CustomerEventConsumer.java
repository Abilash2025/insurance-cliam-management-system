package com.icms.auth.event;

import com.icms.auth.repository.UserRepository;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CustomerEventConsumer {

    private final UserRepository userRepository;

    public CustomerEventConsumer(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @RabbitListener(queues = "auth.customer.queue")
    @Transactional
    public void handleCustomerCreated(CustomerCreatedEvent event) {

        if (event.getEmail() == null || event.getCustomerId() == null) {
            return;
        }

        userRepository.findByEmail(event.getEmail())
                .ifPresent(user -> {

                    user.setCustomerId(event.getCustomerId());

                    userRepository.save(user);
                });
    }
}