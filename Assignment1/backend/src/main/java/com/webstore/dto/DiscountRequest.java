package com.webstore.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record DiscountRequest(
        @NotNull @DecimalMin("0.01") @DecimalMax("99.99") BigDecimal percentage,
        @Size(max = 255) String description,
        LocalDate startDate,
        LocalDate endDate,
        Boolean active) {
}
