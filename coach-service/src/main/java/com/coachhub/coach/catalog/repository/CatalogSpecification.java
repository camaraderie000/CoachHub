package com.coachhub.coach.catalog.repository;

import com.coachhub.coach.catalog.dto.CatalogSearch;
import jakarta.persistence.criteria.Predicate;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

final class CatalogSpecification {

    private CatalogSpecification() {
    }

    static Specification<CatalogOffering> matching(CatalogSearch filter) {
        return (row, query, builder) -> {
            HibernateCriteriaBuilder cb = (HibernateCriteriaBuilder) builder;
            List<Predicate> predicates = new ArrayList<>();

            if (filter.q() != null) {
                predicates.add(cb.ilike(row.<String>get("displayName"),
                        "%" + literal(filter.q()) + "%", '!'));
            }
            if (filter.city() != null) {
                predicates.add(cb.ilike(row.<String>get("city"), literal(filter.city()), '!'));
            }
            if (filter.minExperience() != null) {
                predicates.add(cb.ge(row.<Integer>get("experienceYears"), filter.minExperience()));
            }
            if (filter.minRating() != null) {
                predicates.add(cb.ge(row.<java.math.BigDecimal>get("rating"), filter.minRating()));
            }

            // One view row represents one offering. Every price and format constraint
            // is applied before grouping, including the price used for sorting.
            if (filter.specialization() != null) {
                predicates.add(cb.equal(row.get("specializationCode"), filter.specialization()));
            }
            if (filter.format() != null) {
                predicates.add(cb.equal(row.get("format"), filter.format()));
            }
            if (filter.minPriceMinor() != null) {
                predicates.add(cb.ge(row.<Long>get("priceMinor"), filter.minPriceMinor()));
            }
            if (filter.maxPriceMinor() != null) {
                predicates.add(cb.le(row.<Long>get("priceMinor"), filter.maxPriceMinor()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String literal(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
