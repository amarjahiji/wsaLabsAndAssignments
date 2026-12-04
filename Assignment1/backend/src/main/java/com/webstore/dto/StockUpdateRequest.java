package com.webstore.dto;

import jakarta.validation.constraints.NotNull;

/** Adds (positive) or removes (negative) units of one size and color of a product. */
public record StockUpdateRequest(@NotNull Long sizeId, @NotNull Long colorId, @NotNull Integer adjustment) {
}
