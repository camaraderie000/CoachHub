package com.coachhub.coach.catalog.dto;

import java.util.List;

public record CatalogPage(
        List<CatalogItem> content, int page, int size, long totalElements, long totalPages
) {
}
