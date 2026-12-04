package com.webstore.service;

/**
 * Stock figures for one variant (or the total of a product):
 * current = initial - sold (confirmed, shipped, delivered), available = current - reserved (pending orders).
 */
public record StockLevel(int initialQuantity, long soldQuantity, long reservedQuantity) {

    public long currentQuantity() {
        return initialQuantity - soldQuantity;
    }

    public long availableQuantity() {
        return Math.max(0, currentQuantity() - reservedQuantity);
    }

    public long committedQuantity() {
        return soldQuantity + reservedQuantity;
    }

    public boolean inStock() {
        return availableQuantity() > 0;
    }
}
