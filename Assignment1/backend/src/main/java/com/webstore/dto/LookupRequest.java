package com.webstore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LookupRequest(
        @NotBlank @Size(max = 60) String name,
        @Size(max = 500) String description,
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "must be a hex color like #FF0000") String hexCode,
        Integer sortOrder) {
}
