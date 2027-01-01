package com.coachhub.coach.catalog.service;

import com.coachhub.coach.catalog.cache.CatalogCache;
import com.coachhub.coach.catalog.dto.CatalogPage;
import com.coachhub.coach.catalog.dto.CatalogSearch;
import com.coachhub.coach.catalog.dto.CoachCard;
import com.coachhub.coach.catalog.dto.PublicOffering;
import com.coachhub.coach.catalog.repository.CatalogRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class CatalogService {

    private final CatalogCache cache;
    private final CatalogRepository repository;

    public CatalogService(CatalogCache cache, CatalogRepository repository) {
        this.cache = cache;
        this.repository = repository;
    }

    public CatalogPage search(CatalogSearch filter) {
        return cache.search(filter);
    }

    public CoachCard card(UUID coachId) {
        return cache.card(coachId);
    }

    public List<PublicOffering> offerings(UUID coachId) {
        return repository.offerings(coachId);
    }
}
