package com.icms.auth.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.icms.auth.entity.Role;
import com.icms.auth.entity.User;
import com.icms.auth.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class CustomerEventConsumerTest {

    @Mock
    private UserRepository userRepository;

    private CustomerEventConsumer customerEventConsumer;

    @BeforeEach
    void setUp() {
        customerEventConsumer = new CustomerEventConsumer(userRepository);
    }

    @Test
    void shouldLinkExistingUserToCustomer() {
        User user = createUser("customer@example.com", null);
        CustomerCreatedEvent event = createEvent("customer@example.com", 101L);

        when(userRepository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(user));

        customerEventConsumer.handleCustomerCreated(event);

        assertEquals(101L, user.getCustomerId());
        verify(userRepository).save(user);
    }

    @Test
    void shouldDoNothingWhenUserDoesNotExist() {
        CustomerCreatedEvent event = createEvent("unknown@example.com", 101L);

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        customerEventConsumer.handleCustomerCreated(event);

        verify(userRepository).findByEmail("unknown@example.com");
        verify(userRepository, never()).save(org.mockito.ArgumentMatchers.any(User.class));
    }

    @Test
    void shouldIgnoreEventWhenEmailIsNull() {
        CustomerCreatedEvent event = createEvent(null, 101L);

        customerEventConsumer.handleCustomerCreated(event);

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldIgnoreEventWhenCustomerIdIsNull() {
        CustomerCreatedEvent event =
                createEvent("customer@example.com", null);

        customerEventConsumer.handleCustomerCreated(event);

        verifyNoInteractions(userRepository);
    }

    private User createUser(String email, Long customerId) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash("hashed-password");
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);
        user.setCustomerId(customerId);
        return user;
    }

    private CustomerCreatedEvent createEvent(String email, Long customerId) {
        CustomerCreatedEvent event = new CustomerCreatedEvent();
        event.setEmail(email);
        event.setCustomerId(customerId);
        return event;
    }
}
