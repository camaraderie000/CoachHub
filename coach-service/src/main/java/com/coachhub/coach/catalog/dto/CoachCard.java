package com.coachhub.coach.catalog.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CoachCard(
        UUID id, String displayName, String description, String city,
        int experienceYears, String education, List<String> specializations,
        long minPriceMinor, String currency, BigDecimal rating
) {
}
