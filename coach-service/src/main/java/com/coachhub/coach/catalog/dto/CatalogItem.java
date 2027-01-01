package com.coachhub.coach.catalog.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CatalogItem(
        UUID id, String displayName, String city, int experienceYears,
        long minPriceMinor, String currency, BigDecimal rating
) {
}
