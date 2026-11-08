package com.webstore.dto;

import com.webstore.domain.NamedEntity;

public record LookupRef(Long id, String name, String slug) {

    public static LookupRef from(NamedEntity entity) {
        return new LookupRef(entity.getId(), entity.getName(), entity.getSlug());
    }
}
