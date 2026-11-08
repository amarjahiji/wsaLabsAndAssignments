package com.webstore.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record EarningsReport(
        String period,
        LocalDate from,
        LocalDate to,
        long totalOrders,
        long totalItemsSold,
        BigDecimal totalRevenue,
        BigDecimal averageOrderValue,
        List<EarningsEntry> entries) {
}
