package com.webstore.dto;

import java.math.BigDecimal;

public record EarningsEntry(String period, long orders, long itemsSold, BigDecimal revenue) {
}
