package com.webstore.dto;

import com.webstore.domain.Brand;

public record BrandResponse(Long id, String name, String slug, String description) {

    public static BrandResponse from(Brand brand) {
        return new BrandResponse(brand.getId(), brand.getName(), brand.getSlug(), brand.getDescription());
    }
}
