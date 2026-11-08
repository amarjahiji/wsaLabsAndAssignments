package com.webstore.service;

import com.webstore.domain.Order;
import com.webstore.domain.OrderItem;
import com.webstore.domain.OrderStatus;
import com.webstore.domain.Product;
import com.webstore.dto.ProductSearchCriteria;
import com.webstore.dto.ProductSearchCriteria.Availability;
import com.webstore.util.Slugs;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/** Builds the dynamic WHERE clause of the advanced product search. Every filter is optional and they are combined with AND. */
public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<Product> matching(ProductSearchCriteria criteria, boolean includeInactive) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!includeInactive) {
                predicates.add(cb.isTrue(root.get("active")));
            }
            if (hasText(criteria.q())) {
                String like = "%" + criteria.q().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("description")), like),
                        cb.like(cb.lower(root.get("sku")), like)));
            }
            addLookup(predicates, root, cb, "gender", criteria.gender());
            addLookup(predicates, root, cb, "category", criteria.category());
            addLookup(predicates, root, cb, "brand", criteria.brand());
            addLookup(predicates, root, cb, "size", criteria.size());
            addLookup(predicates, root, cb, "color", criteria.color());
            if (criteria.priceMin() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("price"), criteria.priceMin()));
            }
            if (criteria.priceMax() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("price"), criteria.priceMax()));
            }
            if (criteria.availability() != null) {
                predicates.add(availability(root, query, cb, criteria.availability()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    /** Filters on a lookup relation. Values can be names or ids; comma-separated values are combined with OR (size=M,L). */
    private static void addLookup(List<Predicate> predicates, Root<Product> root, CriteriaBuilder cb,
                                  String attribute, String raw) {
        if (!hasText(raw)) {
            return;
        }
        List<String> slugs = new ArrayList<>();
        List<Long> ids = new ArrayList<>();
        for (String value : raw.split(",")) {
            String trimmed = value.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.chars().allMatch(Character::isDigit)) {
                ids.add(Long.parseLong(trimmed));
            } else {
                slugs.add(Slugs.of(trimmed));
            }
        }
        if (slugs.isEmpty() && ids.isEmpty()) {
            return;
        }
        Join<Product, ?> join = root.join(attribute);
        List<Predicate> any = new ArrayList<>();
        if (!slugs.isEmpty()) {
            any.add(join.get("slug").in(slugs));
        }
        if (!ids.isEmpty()) {
            any.add(join.get("id").in(ids));
        }
        predicates.add(cb.or(any.toArray(Predicate[]::new)));
    }

    /** Correlated subquery: initial_quantity minus units in non-cancelled orders must be above zero (in stock) or not. */
    private static Predicate availability(Root<Product> root, CriteriaQuery<?> query, CriteriaBuilder cb,
                                          Availability availability) {
        Subquery<Long> committed = query.subquery(Long.class);
        Root<OrderItem> item = committed.from(OrderItem.class);
        Join<OrderItem, Order> order = item.join("order");
        committed.select(cb.coalesce(cb.sumAsLong(item.<Integer>get("quantity")), 0L))
                .where(cb.equal(item.get("product"), root), order.get("status").in(OrderStatus.COMMITTED));
        Expression<Number> remaining = cb.diff(root.<Integer>get("initialQuantity"), committed);
        return availability == Availability.IN_STOCK ? cb.gt(remaining, 0) : cb.le(remaining, 0);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
