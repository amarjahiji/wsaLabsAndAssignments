package com.webstore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GenderRequest(
        @NotBlank @Size(max = 60) String name) {
}
