package com.webstore.dto;

import com.webstore.domain.Discount;
import com.webstore.util.Prices;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record DiscountResponse(
        Long id,
        Long productId,
        String productName,
        BigDecimal percentage,
        BigDecimal originalPrice,
        BigDecimal discountedPrice,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        boolean active,
        boolean currentlyActive,
        String createdBy,
        LocalDateTime createdAt) {

    public static DiscountResponse from(Discount d) {
        BigDecimal price = d.getProduct().getPrice();
        return new DiscountResponse(d.getId(), d.getProduct().getId(), d.getProduct().getName(), d.getPercentage(),
                price, Prices.applyDiscount(price, d.getPercentage()), d.getDescription(), d.getStartDate(),
                d.getEndDate(), d.isActive(), d.isCurrentlyActive(LocalDate.now()), d.getCreatedBy(), d.getCreatedAt());
    }
}
