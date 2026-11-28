package com.icms.auth.config;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.icms.auth.entity.Role;
import com.icms.auth.entity.User;
import com.icms.auth.repository.UserRepository;

@Component
@ConditionalOnProperty(
        name = "icms.bootstrap-admin.enabled",
        havingValue = "true"
)
public class AdminBootstrapRunner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminBootstrapRunner(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${icms.bootstrap-admin.email:}") String adminEmail,
            @Value("${icms.bootstrap-admin.password:}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        if (!StringUtils.hasText(adminEmail)
                || !StringUtils.hasText(adminPassword)) {
            throw new IllegalStateException(
                    "Admin bootstrap is enabled, but the required "
                    + "email or password configuration is missing."
            );
        }

        String normalizedEmail =
                adminEmail.trim().toLowerCase();

        Optional<User> existingUser =
                userRepository.findByEmail(normalizedEmail);

        if (existingUser.isPresent()) {

            User user = existingUser.get();

            if (user.getRole() != Role.ADMIN) {
                throw new IllegalStateException(
                        "Admin bootstrap email belongs to a "
                        + "non-Admin account. Bootstrap aborted."
                );
            }

            // Existing Admin: do not change credentials or role.
            return;
        }

        User admin = new User();

        admin.setEmail(normalizedEmail);
        admin.setPasswordHash(
                passwordEncoder.encode(adminPassword)
        );
        admin.setRole(Role.ADMIN);
        admin.setEnabled(true);
        admin.setCustomerId(null);

        userRepository.save(admin);
    }
}