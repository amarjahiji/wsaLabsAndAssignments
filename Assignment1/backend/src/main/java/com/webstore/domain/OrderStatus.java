package com.webstore.domain;

import java.util.EnumSet;
import java.util.Set;

public enum OrderStatus {
    PENDING,
    CONFIRMED,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    // Units in these orders count as sold in the real-time quantity calculation.
    public static final Set<OrderStatus> SOLD = EnumSet.of(CONFIRMED, SHIPPED, DELIVERED);
    // Pending orders hold their units until they are confirmed or cancelled.
    public static final Set<OrderStatus> RESERVED = EnumSet.of(PENDING);
    // Every non-cancelled order uses up stock.
    public static final Set<OrderStatus> COMMITTED = EnumSet.of(PENDING, CONFIRMED, SHIPPED, DELIVERED);

    /** Order workflow: PENDING -> CONFIRMED -> SHIPPED -> DELIVERED; cancelling is only possible before shipping. */
    public boolean canTransitionTo(OrderStatus next) {
        return switch (this) {
            case PENDING -> next == CONFIRMED || next == CANCELLED;
            case CONFIRMED -> next == SHIPPED || next == CANCELLED;
            case SHIPPED -> next == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}
