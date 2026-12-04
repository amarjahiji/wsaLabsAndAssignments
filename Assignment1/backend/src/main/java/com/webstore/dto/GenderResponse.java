package com.webstore.dto;

import com.webstore.domain.Gender;

public record GenderResponse(Long id, String name, String slug) {

    public static GenderResponse from(Gender gender) {
        return new GenderResponse(gender.getId(), gender.getName(), gender.getSlug());
    }
}
