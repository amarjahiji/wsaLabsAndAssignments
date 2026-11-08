package com.webstore.dto;

import java.math.BigDecimal;

public record TopProductEntry(Long productId, String name, String sku, Long unitsSold, BigDecimal revenue) {
}
