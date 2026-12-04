package com.webstore.repository;

import com.webstore.domain.Product;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    long countByActiveTrue();

    List<Product> findByActiveTrue();

    // How many products use a gender, category, brand, size or color. A value that is in use cannot be deleted.
    long countByGenderId(Long genderId);

    long countByCategoryId(Long categoryId);

    long countByBrandId(Long brandId);

    long countBySizeId(Long sizeId);

    long countByColorId(Long colorId);

    // Used while placing an order to prevent overselling.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id in :ids order by p.id")
    List<Product> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);
}
