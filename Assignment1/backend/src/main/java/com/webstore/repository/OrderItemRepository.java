package com.webstore.repository;

import com.webstore.domain.OrderItem;
import com.webstore.domain.OrderStatus;
import com.webstore.dto.TopProductEntry;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    boolean existsByProductId(Long productId);

    // Rows of [productId, sizeId, colorId, total quantity] for the given order statuses.
    @Query("""
            select oi.product.id, oi.size.id, oi.color.id, sum(oi.quantity) from OrderItem oi
            where oi.product.id in :productIds and oi.order.status in :statuses
            group by oi.product.id, oi.size.id, oi.color.id
            """)
    List<Object[]> sumQuantityByVariant(@Param("productIds") Collection<Long> productIds,
                                               @Param("statuses") Collection<OrderStatus> statuses);

    @Query("""
            select new com.webstore.dto.TopProductEntry(
                p.id, p.name, p.sku, sum(oi.quantity), sum(oi.lineTotal))
            from OrderItem oi join oi.product p
            where oi.order.status in :statuses
              and oi.order.createdAt >= :from
              and oi.order.createdAt < :to
            group by p.id, p.name, p.sku
            order by sum(oi.quantity) desc, sum(oi.lineTotal) desc
            """)
    List<TopProductEntry> topProducts(@Param("statuses") Collection<OrderStatus> statuses,
                                      @Param("from") LocalDateTime from,
                                      @Param("to") LocalDateTime to,
                                      Pageable pageable);
}
