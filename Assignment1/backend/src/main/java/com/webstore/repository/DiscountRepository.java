package com.webstore.repository;

import com.webstore.domain.Discount;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DiscountRepository extends JpaRepository<Discount, Long> {

    List<Discount> findByProductIdOrderByStartDateDesc(Long productId);

    List<Discount> findAllByOrderByIdDesc();

    @Query("""
            select d from Discount d
            where d.product.id in :productIds
              and d.active = true
              and d.startDate <= :today
              and (d.endDate is null or d.endDate >= :today)
            """)
    List<Discount> findCurrentlyActive(@Param("productIds") Collection<Long> productIds, @Param("today") LocalDate today);
}
