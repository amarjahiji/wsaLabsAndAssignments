package com.webstore.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** One size and color of a product with the units received into stock. */
public record VariantRequest(@NotNull Long sizeId, @NotNull Long colorId, @NotNull @Min(0) Integer initialQuantity) {
}
