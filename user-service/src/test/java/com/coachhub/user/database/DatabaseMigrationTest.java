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

    // Liquibase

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
                "refresh_sessions",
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
                "002-create-user-roles-table",
                "003-create-refresh-sessions-table"
        );
    }

    // Users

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
    void shouldRejectInvalidDisplayName() {

        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );

        assertThatThrownBy(() ->
                jdbcTemplate.update(
                        """
                        UPDATE users
                        SET display_name = ?
                        WHERE id = ?
                        """,
                        "A",
                        userId
                )
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectNonNormalizedEmail() {

        assertThatThrownBy(() ->
                insertUser(
                        "Ivan@example.com",
                        "IVAN@EXAMPLE.COM"
                )
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    // User roles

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

    // Refresh sessions

    @Test
    void shouldCreateRefreshSession() {

        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );

        UUID familyId = UUID.randomUUID();

        insertRefreshSession(
                userId,
                familyId,
                "a".repeat(64),
                "ACTIVE"
        );

        String status = jdbcTemplate.queryForObject(
                """
                SELECT status
                FROM refresh_sessions
                WHERE family_id = ?
                """,
                String.class,
                familyId
        );

        assertThat(status).isEqualTo("ACTIVE");
    }

    @Test
    void shouldRejectTwoActiveSessionsInSameFamily() {

        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );

        UUID familyId = UUID.randomUUID();

        insertRefreshSession(
                userId,
                familyId,
                "a".repeat(64),
                "ACTIVE"
        );

        assertThatThrownBy(() ->
                insertRefreshSession(
                        userId,
                        familyId,
                        "b".repeat(64),
                        "ACTIVE"
                )
        ).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void shouldAllowUsedAndActiveSessionsInSameFamily() {

        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );

        UUID familyId = UUID.randomUUID();

        insertRefreshSession(
                userId,
                familyId,
                "a".repeat(64),
                "USED"
        );

        insertRefreshSession(
                userId,
                familyId,
                "b".repeat(64),
                "ACTIVE"
        );

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM refresh_sessions
                WHERE family_id = ?
                """,
                Integer.class,
                familyId
        );

        assertThat(count).isEqualTo(2);
    }

    @Test
    void shouldAllowActiveSessionsInDifferentFamilies() {

        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );

        insertRefreshSession(
                userId,
                UUID.randomUUID(),
                "a".repeat(64),
                "ACTIVE"
        );

        insertRefreshSession(
                userId,
                UUID.randomUUID(),
                "b".repeat(64),
                "ACTIVE"
        );

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM refresh_sessions
                WHERE user_id = ?
                  AND status = 'ACTIVE'
                """,
                Integer.class,
                userId
        );

        assertThat(count).isEqualTo(2);
    }

    @Test
    void shouldRejectDuplicateRefreshTokenHash() {

        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );

        String hash = "a".repeat(64);

        insertRefreshSession(
                userId,
                UUID.randomUUID(),
                hash,
                "ACTIVE"
        );

        assertThatThrownBy(() ->
                insertRefreshSession(
                        userId,
                        UUID.randomUUID(),
                        hash,
                        "ACTIVE"
                )
        ).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void shouldRejectUnknownRefreshSessionStatus() {

        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );

        assertThatThrownBy(() ->
                insertRefreshSession(
                        userId,
                        UUID.randomUUID(),
                        "a".repeat(64),
                        "UNKNOWN"
                )
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectRefreshSessionForNonExistingUser() {

        assertThatThrownBy(() ->
                insertRefreshSession(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "a".repeat(64),
                        "ACTIVE"
                )
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectInvalidRefreshSessionExpiration() {

        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );

        assertThatThrownBy(() ->
                jdbcTemplate.update(
                        """
                        INSERT INTO refresh_sessions (
                            id,
                            user_id,
                            family_id,
                            token_hash,
                            status,
                            created_at,
                            expires_at
                        )
                        VALUES (
                            ?, ?, ?, ?, ?,
                            CURRENT_TIMESTAMP,
                            CURRENT_TIMESTAMP - INTERVAL '1 day'
                        )
                        """,
                        UUID.randomUUID(),
                        userId,
                        UUID.randomUUID(),
                        "a".repeat(64),
                        "ACTIVE"
                )
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldDeleteRefreshSessionsWhenUserIsDeleted() {

        UUID userId = insertUser(
                "ivan@example.com",
                "ivan@example.com"
        );

        insertRefreshSession(
                userId,
                UUID.randomUUID(),
                "a".repeat(64),
                "ACTIVE"
        );

        insertRefreshSession(
                userId,
                UUID.randomUUID(),
                "b".repeat(64),
                "REVOKED"
        );

        jdbcTemplate.update(
                "DELETE FROM users WHERE id = ?",
                userId
        );

        Integer sessionCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM refresh_sessions
                WHERE user_id = ?
                """,
                Integer.class,
                userId
        );

        assertThat(sessionCount).isZero();
    }

    // Helper methods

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

    private void insertRefreshSession(
            UUID userId,
            UUID familyId,
            String tokenHash,
            String status
    ) {

        jdbcTemplate.update(
                """
                INSERT INTO refresh_sessions (
                    id,
                    user_id,
                    family_id,
                    token_hash,
                    status,
                    created_at,
                    expires_at
                )
                VALUES (
                    ?, ?, ?, ?, ?,
                    CURRENT_TIMESTAMP,
                    CURRENT_TIMESTAMP + INTERVAL '30 days'
                )
                """,
                UUID.randomUUID(),
                userId,
                familyId,
                tokenHash,
                status
        );
    }
}