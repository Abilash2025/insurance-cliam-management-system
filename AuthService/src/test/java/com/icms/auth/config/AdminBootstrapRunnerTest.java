package com.icms.auth.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.icms.auth.entity.Role;
import com.icms.auth.entity.User;
import com.icms.auth.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapRunnerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ApplicationArguments applicationArguments;

    private AdminBootstrapRunner runner;

    @BeforeEach
    void setUp() {
        runner = new AdminBootstrapRunner(
                userRepository,
                passwordEncoder,
                "admin@icms.example",
                "test-password"
        );
    }

    @Test
    void createsAdminWhenAccountDoesNotExist() {
        when(userRepository.findByEmail("admin@icms.example"))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode("test-password"))
                .thenReturn("encoded-password");

        assertDoesNotThrow(
                () -> runner.run(applicationArguments)
        );

        verify(passwordEncoder).encode("test-password");
        verify(userRepository).save(argThat(user ->
                user.getEmail().equals("admin@icms.example")
                && user.getRole() == Role.ADMIN
                && user.isEnabled()
                && user.getCustomerId() == null
                && user.getPasswordHash().equals("encoded-password")
        ));
    }

    @Test
    void doesNothingWhenAdminAlreadyExists() {
        User existingAdmin = new User();
        existingAdmin.setEmail("admin@icms.example");
        existingAdmin.setRole(Role.ADMIN);
        existingAdmin.setEnabled(true);
        existingAdmin.setPasswordHash("existing-hash");

        when(userRepository.findByEmail("admin@icms.example"))
                .thenReturn(Optional.of(existingAdmin));

        assertDoesNotThrow(
                () -> runner.run(applicationArguments)
        );

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void rejectsExistingNonAdminAccount() {
        User existingCustomer = new User();
        existingCustomer.setEmail("admin@icms.example");
        existingCustomer.setRole(Role.CUSTOMER);

        when(userRepository.findByEmail("admin@icms.example"))
                .thenReturn(Optional.of(existingCustomer));

        assertThrows(
                IllegalStateException.class,
                () -> runner.run(applicationArguments)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void rejectsMissingEmail() {
        AdminBootstrapRunner invalidRunner =
                new AdminBootstrapRunner(
                        userRepository,
                        passwordEncoder,
                        " ",
                        "test-password"
                );

        assertThrows(
                IllegalStateException.class,
                () -> invalidRunner.run(applicationArguments)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void rejectsMissingPassword() {
        AdminBootstrapRunner invalidRunner =
                new AdminBootstrapRunner(
                        userRepository,
                        passwordEncoder,
                        "admin@icms.example",
                        ""
                );

        assertThrows(
                IllegalStateException.class,
                () -> invalidRunner.run(applicationArguments)
        );

        verify(userRepository, never()).save(any(User.class));
    }
}