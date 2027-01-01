package com.coachhub.coach.catalog.dto;

import com.coachhub.coach.offering.entity.TrainingFormat;

import java.util.UUID;

public record PublicOffering(
        UUID id, String title, String specialization, TrainingFormat format,
        int durationMinutes, long priceMinor, String currency
) {
}
