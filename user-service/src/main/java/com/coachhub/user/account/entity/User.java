package com.coachhub.user.account.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "email", nullable = false, length = 254)
    private String email;

    @Column(
            name = "email_normalized",
            nullable = false,
            unique = true,
            length = 254
    )
    private String emailNormalized;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private UserStatus status;

    @Column(name = "moderation_revision", nullable = false)
    private long moderationRevision;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private Set<UserRole> roles = new HashSet<>();

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {
    }

    public User(
            String email,
            String emailNormalized,
            String passwordHash,
            String displayName,
            UserRole role,
            Instant now
    ) {
        this.email = email;
        this.emailNormalized = emailNormalized;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.status = UserStatus.PENDING_EMAIL;
        this.roles.add(role);
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void changeDisplayName(
            String displayName,
            Instant now
    ) {
        this.displayName = displayName;
        this.updatedAt = now;
    }

    public void changePassword(
            String passwordHash,
            Instant now
    ) {
        this.passwordHash = passwordHash;
        this.updatedAt = now;
    }

    public boolean addRole(
            UserRole role,
            Instant now
    ) {
        if (role != UserRole.ATHLETE && role != UserRole.COACH) {
            throw new IllegalArgumentException(
                    "Role cannot be assigned through self-service"
            );
        }

        boolean added = roles.add(role);

        if (added) {
            this.updatedAt = now;
        }

        return added;
    }

    public long getModerationRevision() {
        return moderationRevision;
    }

    public void changeBlockStatus(boolean blocked, Instant now) {
        UserStatus required = blocked ? UserStatus.ACTIVE : UserStatus.BLOCKED;
        if (status != required) {
            throw new IllegalStateException("Invalid account status transition");
        }
        status = blocked ? UserStatus.BLOCKED : UserStatus.ACTIVE;
        moderationRevision++;
        updatedAt = now;
    }

    public boolean hasRole(UserRole role) {
        return roles.contains(role);
    }

    @JsonIgnore
    public String getPasswordHash() {
        return passwordHash;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getEmailNormalized() {
        return emailNormalized;
    }

    public String getDisplayName() {
        return displayName;
    }

    public UserStatus getStatus() {
        return status;
    }

    public Set<UserRole> getRoles() {
        return Set.copyOf(roles);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
