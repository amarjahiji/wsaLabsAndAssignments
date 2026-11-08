package com.webstore.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @Email @Size(max = 120) String email,
        @Size(min = 6, max = 100) String password,
        String role,
        Boolean enabled) {
}
