package com.webstore.dto;

import com.webstore.domain.OrderItem;
import java.math.BigDecimal;

public record OrderItemResponse(
        Long id,
        Long productId,
        String productName,
        String sku,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal discountPercentage,
        BigDecimal lineTotal) {

    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(item.getId(), item.getProduct().getId(), item.getProduct().getName(),
                item.getProduct().getSku(), item.getQuantity(), item.getUnitPrice(), item.getDiscountPercentage(),
                item.getLineTotal());
    }
}
