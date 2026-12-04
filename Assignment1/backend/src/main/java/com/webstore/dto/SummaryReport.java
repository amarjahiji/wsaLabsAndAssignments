package com.webstore.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record SummaryReport(
        BigDecimal totalRevenue,
        long totalOrders,
        Map<String, Long> ordersByStatus,
        long activeProducts,
        long totalClients,
        List<LowStockEntry> lowStockProducts) {

    public record LowStockEntry(Long productId, String name, String sku, String size, String color,
                                long availableQuantity) {
    }
}
