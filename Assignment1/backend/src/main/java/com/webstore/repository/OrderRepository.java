package com.webstore.repository;

import com.webstore.domain.Order;
import com.webstore.domain.OrderStatus;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    List<Order> findByClientIdOrderByCreatedAtDesc(Long clientId);

    boolean existsByClientId(Long clientId);

    long countByStatus(OrderStatus status);

    @Query("""
            select distinct o from Order o
            left join fetch o.items
            where o.status in :statuses
              and o.createdAt >= :from
              and o.createdAt < :to
            """)
    List<Order> findForReport(@Param("statuses") Collection<OrderStatus> statuses,
                              @Param("from") LocalDateTime from,
                              @Param("to") LocalDateTime to);
}
