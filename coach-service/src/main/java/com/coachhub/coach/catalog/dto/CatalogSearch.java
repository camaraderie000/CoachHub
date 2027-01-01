package com.coachhub.coach.catalog.dto;

import com.coachhub.coach.exception.BusinessException;
import com.coachhub.coach.exception.ErrorCode;
import com.coachhub.coach.offering.entity.TrainingFormat;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;

public record CatalogSearch(
        String q, String city, String specialization, TrainingFormat format,
        Long minPriceMinor, Long maxPriceMinor, Integer minExperience, BigDecimal minRating,
        int page, int size, String sort
) {
    private static final Set<String> SORTS = Set.of(
            "price,asc", "price,desc", "experience,asc", "experience,desc",
            "rating,asc", "rating,desc"
    );

    public CatalogSearch {
        q = clean(q, 100);
        city = clean(city, 100);
        specialization = clean(specialization, 50);
        if (specialization != null) {
            specialization = specialization.toUpperCase(Locale.ROOT);
            if (!specialization.matches("[A-Z0-9_]{1,50}")) {
                throw invalid();
            }
        }
        sort = sort.strip().toLowerCase(Locale.ROOT);
        if (!SORTS.contains(sort) || page < 0 || size < 1 || size > 100
                || (long) page * size > Integer.MAX_VALUE) {
            throw invalid();
        }
        if ((minPriceMinor != null && minPriceMinor < 0)
                || (maxPriceMinor != null && maxPriceMinor < 0)
                || (minPriceMinor != null && maxPriceMinor != null && minPriceMinor > maxPriceMinor)
                || (minExperience != null && (minExperience < 0 || minExperience > 80))
                || (minRating != null && (minRating.signum() < 0
                    || minRating.compareTo(BigDecimal.valueOf(5)) > 0))) {
            throw invalid();
        }
    }

    private static String clean(String value, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String result = value.strip();
        if (result.length() > max || result.chars().anyMatch(Character::isISOControl)) {
            throw invalid();
        }
        return result;
    }

    private static BusinessException invalid() {
        return new BusinessException(ErrorCode.INVALID_REQUEST);
    }
}
