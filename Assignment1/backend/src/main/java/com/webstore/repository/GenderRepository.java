package com.webstore.repository;

import com.webstore.domain.Gender;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GenderRepository extends JpaRepository<Gender, Long> {

    List<Gender> findAllByOrderByNameAsc();

    // Used to reject a second entry whose name gives the same slug.
    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);
}
