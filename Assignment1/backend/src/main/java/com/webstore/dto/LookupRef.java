package com.webstore.dto;

import com.webstore.domain.Brand;
import com.webstore.domain.Category;
import com.webstore.domain.Color;
import com.webstore.domain.Gender;
import com.webstore.domain.Size;

/** The short form of a product's gender, category, brand, size or color inside a product response. */
public record LookupRef(Long id, String name, String slug) {

    public static LookupRef from(Gender gender) {
        return new LookupRef(gender.getId(), gender.getName(), gender.getSlug());
    }

    public static LookupRef from(Category category) {
        return new LookupRef(category.getId(), category.getName(), category.getSlug());
    }

    public static LookupRef from(Brand brand) {
        return new LookupRef(brand.getId(), brand.getName(), brand.getSlug());
    }

    public static LookupRef from(Size size) {
        return new LookupRef(size.getId(), size.getName(), size.getSlug());
    }

    public static LookupRef from(Color color) {
        return new LookupRef(color.getId(), color.getName(), color.getSlug());
    }
}
