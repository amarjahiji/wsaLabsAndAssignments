package com.webstore.repository;

import com.webstore.domain.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    // How many variants use a size or color. A size or color that is in use cannot be deleted.
    long countBySizeId(Long sizeId);

    long countByColorId(Long colorId);
}
