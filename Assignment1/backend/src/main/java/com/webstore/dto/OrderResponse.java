package com.webstore.dto;

import com.webstore.domain.Order;
import com.webstore.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        Long clientId,
        String clientName,
        OrderStatus status,
        BigDecimal totalAmount,
        int itemCount,
        String shippingAddress,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<OrderItemResponse> items) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(order.getId(), order.getClient().getId(), order.getClient().getFullName(),
                order.getStatus(), order.getTotalAmount(), order.getItemCount(), order.getShippingAddress(),
                order.getCreatedAt(), order.getUpdatedAt(),
                order.getItems().stream().map(OrderItemResponse::from).toList());
    }
}
