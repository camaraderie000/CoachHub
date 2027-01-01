package com.coachhub.coach.catalog.repository;

import com.coachhub.coach.catalog.dto.CatalogItem;
import com.coachhub.coach.catalog.dto.CatalogPage;
import com.coachhub.coach.catalog.dto.CatalogSearch;
import com.coachhub.coach.catalog.dto.CoachCard;
import com.coachhub.coach.catalog.dto.PublicOffering;
import com.coachhub.coach.exception.BusinessException;
import com.coachhub.coach.exception.ErrorCode;
import com.coachhub.coach.offering.entity.TrainingFormat;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import org.hibernate.Session;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Repository
public class CatalogRepository {

    private final EntityManager em;
    private final JdbcTemplate jdbc;

    public CatalogRepository(EntityManager em, JdbcTemplate jdbc) {
        this.em = em;
        this.jdbc = jdbc;
    }

    public UUID cacheVersion() {
        return jdbc.queryForObject(
                "SELECT version FROM catalog_cache_version WHERE singleton", UUID.class);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CatalogPage search(CatalogSearch filter) {
        CriteriaBuilder cb = em.unwrap(Session.class).getCriteriaBuilder();
        var spec = CatalogSpecification.matching(filter);
        var count = cb.createQuery(Long.class);
        var countRow = count.from(CatalogOffering.class);
        count.select(cb.countDistinct(countRow.get("coachId")))
                .where(spec.toPredicate(countRow, count, cb));
        long total = em.createQuery(count).getSingleResult();
        long pages = (total + filter.size() - 1) / filter.size();
        int offset = filter.page() * filter.size();
        if (offset >= total) {
            return new CatalogPage(List.of(), filter.page(), filter.size(), total, pages);
        }

        var query = cb.createTupleQuery();
        var row = query.from(CatalogOffering.class);
        var id = row.<UUID>get("coachId");
        var name = row.<String>get("displayName");
        var city = row.<String>get("city");
        var experience = row.<Integer>get("experienceYears");
        var rating = row.<BigDecimal>get("rating");
        var minimum = cb.min(row.<Long>get("priceMinor"));
        query.multiselect(id, name, city, experience, minimum, rating)
                .where(spec.toPredicate(row, query, cb))
                .groupBy(id, name, city, experience, rating);

        Expression<?> sort = switch (filter.sort().split(",")[0]) {
            case "experience" -> experience;
            case "rating" -> rating;
            default -> minimum;
        };
        List<jakarta.persistence.criteria.Order> order = new ArrayList<>();
        if (filter.sort().startsWith("rating,")) {
            order.add(cb.asc(cb.<Integer>selectCase().when(cb.isNull(rating), 1).otherwise(0)));
        }
        order.add(filter.sort().endsWith(",desc") ? cb.desc(sort) : cb.asc(sort));
        order.add(cb.asc(id));
        query.orderBy(order);

        List<CatalogItem> content = em.createQuery(query)
                .setFirstResult(offset).setMaxResults(filter.size())
                .getResultList().stream().map(CatalogRepository::item).toList();
        return new CatalogPage(content, filter.page(), filter.size(), total, pages);
    }

    private static CatalogItem item(Tuple row) {
        return new CatalogItem(row.get(0, UUID.class), row.get(1, String.class),
                row.get(2, String.class), row.get(3, Integer.class),
                row.get(4, Long.class), "RUB", row.get(5, BigDecimal.class));
    }

    public CoachCard card(UUID coachId) {
        return jdbc.query("""
                SELECT p.id, p.display_name, p.description, p.city, p.experience_years,
                       p.education, available.min_price, available.rating,
                       ARRAY(SELECT s.specialization_code FROM coach_specializations s
                             WHERE s.coach_id = p.id ORDER BY s.specialization_code) AS codes
                FROM coach_profiles p
                JOIN (SELECT coach_id, min(price_minor) AS min_price, max(rating) AS rating
                      FROM catalog_offerings WHERE coach_id = ? GROUP BY coach_id) available
                  ON available.coach_id = p.id
                """, (rs, index) -> new CoachCard(
                rs.getObject("id", UUID.class), rs.getString("display_name"),
                rs.getString("description"), rs.getString("city"), rs.getInt("experience_years"),
                rs.getString("education"), List.of((String[]) rs.getArray("codes").getArray()),
                rs.getLong("min_price"), "RUB", rs.getBigDecimal("rating")
        ), coachId).stream().findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.COACH_NOT_FOUND));
    }

    public List<PublicOffering> offerings(UUID coachId) {
        var rows = jdbc.query("""
                SELECT offering_id, title, specialization_code, format, duration_minutes,
                       price_minor, currency
                FROM catalog_offerings WHERE coach_id = ?
                ORDER BY price_minor, offering_id
                """, (rs, index) -> new PublicOffering(
                rs.getObject("offering_id", UUID.class), rs.getString("title"),
                rs.getString("specialization_code"), TrainingFormat.valueOf(rs.getString("format")),
                rs.getInt("duration_minutes"), rs.getLong("price_minor"), rs.getString("currency")
        ), coachId);
        if (rows.isEmpty()) {
            throw new BusinessException(ErrorCode.COACH_NOT_FOUND);
        }
        return rows;
    }
}
