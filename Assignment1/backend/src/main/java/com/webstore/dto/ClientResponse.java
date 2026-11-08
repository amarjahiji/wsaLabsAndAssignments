package com.webstore.dto;

import com.webstore.domain.Client;
import java.time.LocalDateTime;

public record ClientResponse(
        Long id,
        Long userId,
        String username,
        String firstName,
        String lastName,
        String email,
        String phone,
        String address,
        String city,
        String postalCode,
        String country,
        LocalDateTime createdAt) {

    public static ClientResponse from(Client c) {
        Long userId = c.getUser() == null ? null : c.getUser().getId();
        String username = c.getUser() == null ? null : c.getUser().getUsername();
        return new ClientResponse(c.getId(), userId, username, c.getFirstName(), c.getLastName(), c.getEmail(),
                c.getPhone(), c.getAddress(), c.getCity(), c.getPostalCode(), c.getCountry(), c.getCreatedAt());
    }
}
