package com.coachhub.coach.catalog.controller;

import com.coachhub.coach.catalog.dto.CatalogPage;
import com.coachhub.coach.catalog.dto.CatalogSearch;
import com.coachhub.coach.catalog.dto.CoachCard;
import com.coachhub.coach.catalog.dto.PublicOffering;
import com.coachhub.coach.catalog.service.CatalogService;
import com.coachhub.coach.offering.entity.TrainingFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/coaches")
public class CatalogController {

    private final CatalogService service;

    public CatalogController(CatalogService service) {
        this.service = service;
    }

    @GetMapping
    public CatalogPage search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String specialization,
            @RequestParam(required = false) TrainingFormat format,
            @RequestParam(required = false) Long minPriceMinor,
            @RequestParam(required = false) Long maxPriceMinor,
            @RequestParam(required = false) Integer minExperience,
            @RequestParam(required = false) BigDecimal minRating,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "price,asc") String sort
    ) {
        return service.search(new CatalogSearch(
                q, city, specialization, format, minPriceMinor, maxPriceMinor,
                minExperience, minRating, page, size, sort));
    }

    @GetMapping("/{coachId}")
    public CoachCard card(@PathVariable UUID coachId) {
        return service.card(coachId);
    }

    @GetMapping("/{coachId}/offerings")
    public List<PublicOffering> offerings(@PathVariable UUID coachId) {
        return service.offerings(coachId);
    }
}
