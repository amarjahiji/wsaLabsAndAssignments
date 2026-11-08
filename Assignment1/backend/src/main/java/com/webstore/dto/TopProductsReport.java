package com.webstore.dto;

import java.time.LocalDate;
import java.util.List;

public record TopProductsReport(LocalDate from, LocalDate to, int limit, List<TopProductEntry> products) {
}
