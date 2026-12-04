package com.webstore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** sortOrder is optional; it defaults to 0. */
public record SizeRequest(
        @NotBlank @Size(max = 60) String name,
        Integer sortOrder) {
}
