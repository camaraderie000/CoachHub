package com.coachhub.user.admin;

import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

@Component
@Profile("admin-init")
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;
    private final Environment environment;
    private final Validator validator;

    public AdminInitializer(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            TransactionTemplate transactionTemplate,
            Environment environment,
            Validator validator
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.transactionTemplate = transactionTemplate;
        this.environment = environment;
        this.validator = validator;
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = environment.getRequiredProperty("ADMIN_EMAIL").strip().toLowerCase(Locale.ROOT);
        String password = environment.getRequiredProperty("ADMIN_PASSWORD");
        String displayName = environment.getProperty("ADMIN_DISPLAY_NAME", "Administrator").strip();
        AdminCredentials credentials = new AdminCredentials(email, password, displayName);

        if (!validator.validate(credentials).isEmpty()
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Invalid administrator credentials");
        }

        String passwordHash = passwordEncoder.encode(password);
        transactionTemplate.executeWithoutResult(transaction -> {
            UUID userId = UUID.randomUUID();
            int inserted = jdbcTemplate.update(
                    """
                    INSERT INTO users (id, email, email_normalized, password_hash, display_name, status)
                    VALUES (?, ?, ?, ?, ?, 'ACTIVE')
                    ON CONFLICT (email_normalized) DO NOTHING
                    """,
                    userId, email, email, passwordHash, displayName
            );

            if (inserted == 0) {
                Boolean administratorExists = jdbcTemplate.queryForObject(
                        """
                        SELECT EXISTS (
                            SELECT 1 FROM users u
                            JOIN user_roles r ON r.user_id = u.id
                            WHERE u.email_normalized = ? AND r.role = 'ADMIN'
                        )
                        """, Boolean.class, email
                );
                if (Boolean.TRUE.equals(administratorExists)) {
                    log.info("Administrator already exists");
                    return;
                }
                throw new IllegalStateException("The email is already assigned to a non-admin account");
            }

            jdbcTemplate.update("INSERT INTO user_roles (user_id, role) VALUES (?, 'ADMIN')", userId);
            log.info("Administrator account created");
        });
    }

    private record AdminCredentials(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 12, max = 72) String password,
            @NotBlank @Size(min = 2, max = 100) String displayName
    ) {
        @Override
        public String toString() {
            return "AdminCredentials[REDACTED]";
        }
    }
}
