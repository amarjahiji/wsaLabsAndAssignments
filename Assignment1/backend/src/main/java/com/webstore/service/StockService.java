package com.webstore.service;

import com.webstore.domain.OrderStatus;
import com.webstore.domain.Product;
import com.webstore.repository.OrderItemRepository;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class StockService {

    private final OrderItemRepository orderItemRepository;

    public StockService(OrderItemRepository orderItemRepository) {
        this.orderItemRepository = orderItemRepository;
    }

    public StockLevel levelOf(Product product) {
        return levelsOf(List.of(product)).get(product.getId());
    }

    /** Calculates stock for many products with two grouped queries instead of one query per product. */
    public Map<Long, StockLevel> levelsOf(Collection<Product> products) {
        List<Long> ids = products.stream().map(Product::getId).toList();
        Map<Long, Long> sold = sum(ids, OrderStatus.SOLD);
        Map<Long, Long> reserved = sum(ids, OrderStatus.RESERVED);
        Map<Long, StockLevel> levels = new HashMap<>();
        for (Product product : products) {
            levels.put(product.getId(), new StockLevel(product.getInitialQuantity(),
                    sold.getOrDefault(product.getId(), 0L), reserved.getOrDefault(product.getId(), 0L)));
        }
        return levels;
    }

    private Map<Long, Long> sum(List<Long> ids, Set<OrderStatus> statuses) {
        Map<Long, Long> result = new HashMap<>();
        if (ids.isEmpty()) {
            return result;
        }
        for (Object[] row : orderItemRepository.sumQuantityByProduct(ids, statuses)) {
            result.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return result;
    }
}
