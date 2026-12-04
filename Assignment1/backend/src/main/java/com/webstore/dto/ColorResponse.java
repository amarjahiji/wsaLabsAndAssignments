package com.webstore.dto;

import com.webstore.domain.Color;

public record ColorResponse(Long id, String name, String slug, String hexCode) {

    public static ColorResponse from(Color color) {
        return new ColorResponse(color.getId(), color.getName(), color.getSlug(), color.getHexCode());
    }
}
