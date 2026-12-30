package com.coachhub.coach.profile.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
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
@Table(name = "coach_profiles")
public class CoachProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(
            name = "user_id",
            nullable = false,
            unique = true,
            updatable = false
    )
    private UUID userId;

    @Column(
            name = "display_name",
            nullable = false,
            length = 100
    )
    private String displayName;

    @Column(
            name = "description",
            nullable = false,
            length = 3000
    )
    private String description;

    @Column(
            name = "city",
            nullable = false,
            length = 100
    )
    private String city;

    @Column(name = "experience_years", nullable = false)
    private int experienceYears;

    @Column(
            name = "education",
            nullable = false,
            length = 1000
    )
    private String education;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "coach_specializations",
            joinColumns = @JoinColumn(name = "coach_id")
    )
    @Column(
            name = "specialization_code",
            nullable = false,
            length = 50
    )
    private Set<String> specializations = new HashSet<>();

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CoachProfile() {
    }

    public CoachProfile(
            UUID userId,
            String displayName,
            String description,
            String city,
            int experienceYears,
            String education,
            Set<String> specializations,
            Instant now
    ) {
        this.userId = userId;
        this.displayName = displayName;
        this.description = description;
        this.city = city;
        this.experienceYears = experienceYears;
        this.education = education;
        this.specializations.addAll(specializations);
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void update(
            String displayName,
            String description,
            String city,
            Integer experienceYears,
            String education,
            Set<String> specializations,
            Instant now
    ) {
        if (displayName != null) {
            this.displayName = displayName;
        }

        if (description != null) {
            this.description = description;
        }

        if (city != null) {
            this.city = city;
        }

        if (experienceYears != null) {
            this.experienceYears = experienceYears;
        }

        if (education != null) {
            this.education = education;
        }

        if (specializations != null) {
            this.specializations.clear();
            this.specializations.addAll(specializations);
        }

        this.updatedAt = now;
    }

    public boolean hasSpecialization(String code) {
        return specializations.contains(code);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public String getCity() {
        return city;
    }

    public int getExperienceYears() {
        return experienceYears;
    }

    public String getEducation() {
        return education;
    }

    public Set<String> getSpecializations() {
        return Set.copyOf(specializations);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}