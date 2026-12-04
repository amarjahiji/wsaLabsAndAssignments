package com.webstore.repository;

import com.webstore.domain.Size;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SizeRepository extends JpaRepository<Size, Long> {

    // Sizes are listed in their natural order (XS, S, M, ...), not alphabetically.
    List<Size> findAllByOrderBySortOrderAscNameAsc();

    // Used to reject a second entry whose name gives the same slug.
    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);
}
