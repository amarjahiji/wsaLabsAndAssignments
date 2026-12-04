package com.webstore.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record QuantityResponse(
        @JsonProperty("product_id") Long productId,
        @JsonProperty("name") String name,
        @JsonProperty("initial_quantity") int initialQuantity,
        @JsonProperty("sold_quantity") long soldQuantity,
        @JsonProperty("current_quantity") long currentQuantity,
        @JsonProperty("reserved_quantity") long reservedQuantity,
        @JsonProperty("available_quantity") long availableQuantity,
        @JsonProperty("in_stock") boolean inStock,
        @JsonProperty("variants") List<VariantQuantity> variants) {

    /** The same figures for one size and color. The fields above are the totals over all variants. */
    public record VariantQuantity(
            @JsonProperty("size") String size,
            @JsonProperty("color") String color,
            @JsonProperty("initial_quantity") int initialQuantity,
            @JsonProperty("sold_quantity") long soldQuantity,
            @JsonProperty("current_quantity") long currentQuantity,
            @JsonProperty("reserved_quantity") long reservedQuantity,
            @JsonProperty("available_quantity") long availableQuantity,
            @JsonProperty("in_stock") boolean inStock) {
    }
}
