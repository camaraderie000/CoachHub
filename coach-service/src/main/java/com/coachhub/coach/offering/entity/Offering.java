package com.coachhub.coach.offering.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "offerings")
public class Offering {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(
            name = "coach_id",
            nullable = false,
            updatable = false
    )
    private UUID coachId;

    @Column(
            name = "title",
            nullable = false,
            length = 150
    )
    private String title;

    @Column(
            name = "specialization_code",
            nullable = false,
            length = 50
    )
    private String specializationCode;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "format",
            nullable = false,
            length = 20
    )
    private TrainingFormat format;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "price_minor", nullable = false)
    private long priceMinor;

    @Column(
            name = "currency",
            nullable = false,
            length = 3,
            updatable = false
    )
    private String currency;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Offering() {
    }

    public Offering(
            UUID coachId,
            String title,
            String specializationCode,
            TrainingFormat format,
            int durationMinutes,
            long priceMinor,
            Instant now
    ) {
        this.coachId = coachId;
        this.title = title;
        this.specializationCode = specializationCode;
        this.format = format;
        this.durationMinutes = durationMinutes;
        this.priceMinor = priceMinor;
        this.currency = "RUB";
        this.active = true;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void update(
            String title,
            String specializationCode,
            TrainingFormat format,
            Integer durationMinutes,
            Long priceMinor,
            Boolean active,
            Instant now
    ) {
        if (title != null) {
            this.title = title;
        }

        if (specializationCode != null) {
            this.specializationCode = specializationCode;
        }

        if (format != null) {
            this.format = format;
        }

        if (durationMinutes != null) {
            this.durationMinutes = durationMinutes;
        }

        if (priceMinor != null) {
            this.priceMinor = priceMinor;
        }

        if (active != null) {
            this.active = active;
        }

        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCoachId() {
        return coachId;
    }

    public String getTitle() {
        return title;
    }

    public String getSpecializationCode() {
        return specializationCode;
    }

    public TrainingFormat getFormat() {
        return format;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public long getPriceMinor() {
        return priceMinor;
    }

    public String getCurrency() {
        return currency;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}