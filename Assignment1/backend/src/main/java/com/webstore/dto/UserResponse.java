package com.webstore.dto;

import com.webstore.domain.User;
import java.time.LocalDateTime;

public record UserResponse(Long id, String username, String email, String role, boolean enabled, LocalDateTime createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getRole().getName(),
                user.isEnabled(), user.getCreatedAt());
    }
}
