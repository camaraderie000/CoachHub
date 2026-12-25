package com.coachhub.user.database;

import com.coachhub.user.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@Transactional
class DatabaseMigrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldCreateRequiredTables() {
        List<String> tables = jdbcTemplate.queryForList(
                """
                SELECT table_name
                FROM information_schema.tables
                WHERE table_schema = 'public'
                """,
                String.class
        );
        assertThat(tables).contains(
                "users",
                "user_roles",
                "databasechangelog",
                "databasechangeloglock"
        );
    }

    @Test
    void shouldApplyUserMigrations() {
        List<String> migrations = jdbcTemplate.queryForList(
                """
                SELECT id
                FROM databasechangelog
                """,
                String.class
        );
        assertThat(migrations).contains(
                "001-create-users-table",
                "002-create-user-roles-table"
        );
    }

    @Test
    void shouldCreateUserWithPendingEmailStatus() {
        UUID userId = insertUser(
                "Ivan@example.com",
                "ivan@example.com"
        );
        String status = jdbcTemplate.queryForObject(
                """
                SELECT status
                FROM users
                WHERE id = ?
                """,
                String.class,
                userId
        );
        assertThat(status).isEqualTo("PENDING_EMAIL");
    }

    @Test
    void shouldRejectDuplicateNormalizedEmail() {
        insertUser(
                "Ivan@example.com",
                "ivan@example.com"
        );
        assertThatThrownBy(() ->
                insertUser(
                        "IVAN@example.com",
                        "ivan@example.com"
                )
        ).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void shouldAllowMultipleRolesForOneUser() {
        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );
        insertRole(userId, "ATHLETE");
        insertRole(userId, "COACH");
        List<String> roles = jdbcTemplate.queryForList(
                """
                SELECT role
                FROM user_roles
                WHERE user_id = ?
                """,
                String.class,
                userId
        );
        assertThat(roles)
                .containsExactlyInAnyOrder("ATHLETE", "COACH");
    }

    @Test
    void shouldRejectDuplicateRole() {
        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );
        insertRole(userId, "ATHLETE");
        assertThatThrownBy(() ->
                insertRole(userId, "ATHLETE")
        ).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void shouldRejectUnknownRole() {
        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );
        assertThatThrownBy(() ->
                insertRole(userId, "SUPER_ADMIN")
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectRoleForNonExistingUser() {
        UUID nonExistingUserId = UUID.randomUUID();
        assertThatThrownBy(() ->
                insertRole(nonExistingUserId, "ATHLETE")
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectUnknownUserStatus() {
        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );
        assertThatThrownBy(() ->
                jdbcTemplate.update(
                        """
                        UPDATE users
                        SET status = ?
                        WHERE id = ?
                        """,
                        "UNKNOWN",
                        userId
                )
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldDeleteRolesWhenUserIsDeleted() {
        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );
        insertRole(userId, "ATHLETE");
        insertRole(userId, "COACH");
        jdbcTemplate.update(
                "DELETE FROM users WHERE id = ?",
                userId
        );
        Integer roleCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM user_roles
                WHERE user_id = ?
                """,
                Integer.class,
                userId
        );
        assertThat(roleCount).isZero();
    }

    private UUID insertUser(
            String email,
            String normalizedEmail
    ) {
        UUID userId = UUID.randomUUID();
        jdbcTemplate.update(
                """
                INSERT INTO users (
                    id,
                    email,
                    email_normalized,
                    password_hash,
                    display_name
                )
                VALUES (?, ?, ?, ?, ?)
                """,
                userId,
                email,
                normalizedEmail,
                "test-hash-placeholder",
                "Иван Петров"
        );
        return userId;
    }

    private void insertRole(UUID userId, String role) {
        jdbcTemplate.update(
                """
                INSERT INTO user_roles (
                    user_id,
                    role
                )
                VALUES (?, ?)
                """,
                userId,
                role
        );
    }
}