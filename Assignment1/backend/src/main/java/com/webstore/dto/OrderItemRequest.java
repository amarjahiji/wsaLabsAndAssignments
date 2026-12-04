package com.webstore.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record OrderItemRequest(
        @NotNull Long productId,
        @NotNull Long sizeId,
        @NotNull Long colorId,
        @NotNull @Min(1) @Max(100) Integer quantity) {
}
