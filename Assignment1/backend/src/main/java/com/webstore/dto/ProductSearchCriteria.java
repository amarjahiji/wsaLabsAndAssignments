package com.webstore.dto;

import java.math.BigDecimal;

public record ProductSearchCriteria(
        String q,
        String gender,
        String category,
        String brand,
        String size,
        String color,
        BigDecimal priceMin,
        BigDecimal priceMax,
        Availability availability,
        boolean includeInactive) {

    public enum Availability {
        IN_STOCK,
        OUT_OF_STOCK
    }
}
