package com.webstore.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record ProductRequest(
        @NotBlank @Size(max = 40) String sku,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 2000) String description,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
        @NotNull Long genderId,
        @NotNull Long categoryId,
        @NotNull Long brandId,
        // At least one size and color combination, each with its own stock.
        @NotEmpty @Size(max = 100) List<@Valid VariantRequest> variants,
        @Size(max = 500) String imageUrl,
        Boolean active) {
}
