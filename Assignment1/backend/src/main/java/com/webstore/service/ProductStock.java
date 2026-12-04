package com.webstore.service;

import com.webstore.domain.ProductVariant;
import java.util.List;
import java.util.Optional;

/** Stock of one product: one level per variant (size and color), and the product total as their sum. */
public record ProductStock(List<VariantStock> variants) {

    public record VariantStock(ProductVariant variant, StockLevel level) {
    }

    public StockLevel total() {
        int initial = 0;
        long sold = 0;
        long reserved = 0;
        for (VariantStock v : variants) {
            initial += v.level().initialQuantity();
            sold += v.level().soldQuantity();
            reserved += v.level().reservedQuantity();
        }
        return new StockLevel(initial, sold, reserved);
    }

    public Optional<StockLevel> forVariant(Long sizeId, Long colorId) {
        return variants.stream()
                .filter(v -> v.variant().is(sizeId, colorId))
                .map(VariantStock::level)
                .findFirst();
    }
}
