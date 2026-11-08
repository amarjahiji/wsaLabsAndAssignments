package com.webstore.domain;

import com.webstore.util.Slugs;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

/**
 * Base class for the lookup tables (genders, categories, brands, sizes, colors).
 * The slug is derived from the name and is what the search API matches against.
 */
@MappedSuperclass
public abstract class NamedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String name;

    @Column(nullable = false, unique = true, length = 80)
    private String slug;

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name == null ? null : name.trim();
        this.slug = Slugs.of(name);
    }

    public String getSlug() {
        return slug;
    }
}
