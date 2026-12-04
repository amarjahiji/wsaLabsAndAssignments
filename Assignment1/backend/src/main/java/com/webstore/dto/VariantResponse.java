package com.webstore.dto;

import com.webstore.service.StockLevel;
import com.webstore.domain.ProductVariant;

public record VariantResponse(
        Long id,
        LookupRef size,
        LookupRef color,
        int initialQuantity,
        long soldQuantity,
        long currentQuantity,
        long reservedQuantity,
        long availableQuantity,
        boolean inStock) {

    public static VariantResponse from(ProductVariant variant, StockLevel level) {
        return new VariantResponse(variant.getId(), LookupRef.from(variant.getSize()), LookupRef.from(variant.getColor()),
                level.initialQuantity(), level.soldQuantity(), level.currentQuantity(), level.reservedQuantity(),
                level.availableQuantity(), level.inStock());
    }
}
