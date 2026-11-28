
package com.icms.auth.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.icms.auth.entity.Role;
import com.icms.auth.entity.User;
import com.icms.auth.repository.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
        userRepository.flush();
    }

    @Test
    void shouldPersistAndRetrieveUser() {
        User user = createUser(
                "customer@example.com",
                "hashed-password",
                Role.CUSTOMER,
                true,
                101L
        );

        User savedUser = userRepository.saveAndFlush(user);

        assertNotNull(savedUser.getId());

        Optional<User> retrievedUser =
                userRepository.findByEmail("customer@example.com");

        assertTrue(retrievedUser.isPresent());

        User actual = retrievedUser.get();

        assertEquals("customer@example.com", actual.getEmail());
        assertEquals("hashed-password", actual.getPasswordHash());
        assertEquals(Role.CUSTOMER, actual.getRole());
        assertTrue(actual.isEnabled());
        assertEquals(101L, actual.getCustomerId());
    }

    @Test
    void shouldPersistUserWithoutCustomerId() {
        User user = createUser(
                "admin@example.com",
                "hashed-password",
                Role.ADMIN,
                true,
                null
        );

        User savedUser = userRepository.saveAndFlush(user);

        assertNotNull(savedUser.getId());

        User retrievedUser = userRepository.findById(savedUser.getId())
                .orElseThrow();

        assertNull(retrievedUser.getCustomerId());
        assertEquals(Role.ADMIN, retrievedUser.getRole());
    }

    @Test
    void shouldRejectDuplicateEmailAtDatabaseLevel() {
        User firstUser = createUser(
                "duplicate@example.com",
                "hash-one",
                Role.CUSTOMER,
                true,
                null
        );

        userRepository.saveAndFlush(firstUser);

        User secondUser = createUser(
                "duplicate@example.com",
                "hash-two",
                Role.CLAIMS_OFFICER,
                true,
                null
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(secondUser)
        );
    }
    @Test
    void shouldRejectInvalidRoleAtDatabaseLevel() {
        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        INSERT INTO users
                            (email, password_hash, role, enabled,
                             created_at, updated_at)
                        VALUES
                            (?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                        """,
                        "invalid-role@example.com",
                        "hashed-password",
                        "INVALID_ROLE",
                        true
                )
        );
    }

    private User createUser(
            String email,
            String passwordHash,
            Role role,
            boolean enabled,
            Long customerId) {

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        user.setRole(role);
        user.setEnabled(enabled);
        user.setCustomerId(customerId);

        return user;
    }
}
