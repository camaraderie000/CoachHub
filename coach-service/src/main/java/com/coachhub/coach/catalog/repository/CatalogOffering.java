package com.coachhub.coach.catalog.repository;

import com.coachhub.coach.offering.entity.TrainingFormat;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Immutable
@Table(name = "catalog_offerings")
public class CatalogOffering {

    @Id
    @Column(name = "offering_id")
    private UUID offeringId;

    @Column(name = "coach_id")
    private UUID coachId;

    @Column(name = "display_name", length = 100)
    private String displayName;

    @Column(length = 100)
    private String city;

    @Column(name = "experience_years")
    private int experienceYears;

    @Column(name = "specialization_code", length = 50)
    private String specializationCode;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private TrainingFormat format;

    @Column(name = "price_minor")
    private long priceMinor;

    @Column(precision = 3, scale = 2)
    private BigDecimal rating;

    protected CatalogOffering() {
    }
}
