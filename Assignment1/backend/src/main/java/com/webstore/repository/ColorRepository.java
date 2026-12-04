package com.webstore.repository;

import com.webstore.domain.Color;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ColorRepository extends JpaRepository<Color, Long> {

    List<Color> findAllByOrderByNameAsc();

    // Used to reject a second entry whose name gives the same slug.
    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);
}
