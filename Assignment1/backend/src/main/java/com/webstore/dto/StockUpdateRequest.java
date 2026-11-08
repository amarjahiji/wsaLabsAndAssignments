package com.webstore.dto;

import jakarta.validation.constraints.NotNull;

public record StockUpdateRequest(@NotNull Integer adjustment) {
}
