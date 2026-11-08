package com.webstore.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        BigDecimal price,
        BigDecimal discountPercentage,
        BigDecimal finalPrice,
        LookupRef gender,
        LookupRef category,
        LookupRef brand,
        LookupRef size,
        LookupRef color,
        int initialQuantity,
        long soldQuantity,
        long currentQuantity,
        long availableQuantity,
        boolean inStock,
        String imageUrl,
        boolean active,
        LocalDateTime createdAt) {
}
