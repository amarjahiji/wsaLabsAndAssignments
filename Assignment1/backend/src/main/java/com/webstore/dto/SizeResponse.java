package com.webstore.dto;

import com.webstore.domain.Size;

public record SizeResponse(Long id, String name, String slug, Integer sortOrder) {

    public static SizeResponse from(Size size) {
        return new SizeResponse(size.getId(), size.getName(), size.getSlug(), size.getSortOrder());
    }
}
