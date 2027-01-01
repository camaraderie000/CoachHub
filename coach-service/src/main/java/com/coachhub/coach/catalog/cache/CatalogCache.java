package com.coachhub.coach.catalog.cache;

import com.coachhub.coach.catalog.dto.CatalogPage;
import com.coachhub.coach.catalog.dto.CatalogSearch;
import com.coachhub.coach.catalog.dto.CoachCard;
import com.coachhub.coach.catalog.repository.CatalogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;
import java.util.function.Supplier;

@Component
public class CatalogCache {

    private static final Logger log = LoggerFactory.getLogger(CatalogCache.class);
    private static final String PREFIX = "coachhub:catalog:v1:";

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final CatalogRepository repository;
    private final boolean enabled;
    private final Duration searchTtl;
    private final Duration cardTtl;

    public CatalogCache(
            StringRedisTemplate redis, ObjectMapper mapper, CatalogRepository repository,
            @Value("${app.catalog.cache-enabled:true}") boolean enabled,
            @Value("${app.catalog.search-ttl:2m}") Duration searchTtl,
            @Value("${app.catalog.card-ttl:10m}") Duration cardTtl
    ) {
        this.redis = redis;
        this.mapper = mapper;
        this.repository = repository;
        this.enabled = enabled;
        this.searchTtl = searchTtl;
        this.cardTtl = cardTtl;
    }

    public CatalogPage search(CatalogSearch search) {
        if (!enabled || search.page() != 0) {
            return repository.search(search);
        }
        String fingerprint;
        try {
            byte[] bytes = mapper.writeValueAsBytes(search);
            fingerprint = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (JsonProcessingException | NoSuchAlgorithmException failure) {
            return repository.search(search);
        }
        return cached("search:" + fingerprint, searchTtl, CatalogPage.class, () -> repository.search(search));
    }

    public CoachCard card(UUID id) {
        if (!enabled) {
            return repository.card(id);
        }
        return cached("card:" + id, cardTtl, CoachCard.class, () -> repository.card(id));
    }

    private <T> T cached(String suffix, Duration ttl, Class<T> type, Supplier<T> load) {
        // A late write after a concurrent change only populates the old namespace.
        String key = PREFIX + repository.cacheVersion() + ":" + suffix;
        try {
            String value = redis.opsForValue().get(key);
            if (value != null) {
                T hit = mapper.readValue(value, type);
                if (hit != null) {
                    return hit;
                }
            }
        } catch (DataAccessException | IllegalStateException unavailable) {
            log.debug("Catalog cache unavailable, reading PostgreSQL");
            return load.get();
        } catch (JsonProcessingException malformed) {
            log.debug("Discarding malformed catalog cache entry");
        }

        T fresh = load.get();
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(fresh), ttl);
        } catch (DataAccessException | IllegalStateException | JsonProcessingException failure) {
            log.debug("Could not cache catalog response");
        }
        return fresh;
    }
}
