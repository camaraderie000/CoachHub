package com.coachhub.user.account.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "athlete_profiles")
public class AthleteProfile {

    @Id
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "goals", length = 1000)
    private String goals;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AthleteProfile() {
    }

    public AthleteProfile(UUID userId, Instant now) {
        this.userId = userId;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void update(
            String city,
            String goals,
            Instant now
    ) {
        if (city != null) {
            this.city = city;
        }

        if (goals != null) {
            this.goals = goals;
        }

        this.updatedAt = now;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getCity() {
        return city;
    }

    public String getGoals() {
        return goals;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}