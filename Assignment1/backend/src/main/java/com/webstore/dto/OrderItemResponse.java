package com.webstore.dto;

import com.webstore.domain.OrderItem;
import java.math.BigDecimal;

public record OrderItemResponse(
        Long id,
        Long productId,
        String productName,
        String sku,
        String size,
        String color,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal discountPercentage,
        BigDecimal lineTotal) {

    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(item.getId(), item.getProduct().getId(), item.getProduct().getName(),
                item.getProduct().getSku(), item.getSize().getName(), item.getColor().getName(), item.getQuantity(),
                item.getUnitPrice(), item.getDiscountPercentage(), item.getLineTotal());
    }
}
