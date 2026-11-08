package com.webstore.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClientRequest(
        @NotBlank @Size(max = 60) String firstName,
        @NotBlank @Size(max = 60) String lastName,
        @NotBlank @Email @Size(max = 120) String email,
        @Size(max = 30) String phone,
        @Size(max = 255) String address,
        @Size(max = 80) String city,
        @Size(max = 20) String postalCode,
        @Size(max = 80) String country) {
}
