package com.webstore.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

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
        // Distinct sizes and colors the product comes in, and every combination with its own stock.
        List<LookupRef> sizes,
        List<LookupRef> colors,
        List<VariantResponse> variants,
        // Totals over all variants.
        int initialQuantity,
        long soldQuantity,
        long currentQuantity,
        long availableQuantity,
        boolean inStock,
        String imageUrl,
        boolean active,
        LocalDateTime createdAt) {
}
