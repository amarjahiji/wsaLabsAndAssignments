package com.webstore.service;

import com.webstore.domain.OrderStatus;
import com.webstore.domain.Product;
import com.webstore.domain.ProductVariant;
import com.webstore.repository.OrderItemRepository;
import java.util.ArrayList;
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

    public ProductStock levelOf(Product product) {
        return levelsOf(List.of(product)).get(product.getId());
    }

    /**
     * Calculates stock per variant (size and color) for many products with two grouped queries instead of one
     * query per product: initial quantity (product_variants) minus units in sold and reserved orders (order_items).
     */
    public Map<Long, ProductStock> levelsOf(Collection<Product> products) {
        List<Long> ids = products.stream().map(Product::getId).toList();
        Map<String, Long> sold = sum(ids, OrderStatus.SOLD);
        Map<String, Long> reserved = sum(ids, OrderStatus.RESERVED);
        Map<Long, ProductStock> levels = new HashMap<>();
        for (Product product : products) {
            List<ProductStock.VariantStock> variants = new ArrayList<>();
            for (ProductVariant v : product.getVariants()) {
                String key = key(product.getId(), v.getSize().getId(), v.getColor().getId());
                variants.add(new ProductStock.VariantStock(v, new StockLevel(v.getInitialQuantity(),
                        sold.getOrDefault(key, 0L), reserved.getOrDefault(key, 0L))));
            }
            levels.put(product.getId(), new ProductStock(variants));
        }
        return levels;
    }

    private Map<String, Long> sum(List<Long> ids, Set<OrderStatus> statuses) {
        Map<String, Long> result = new HashMap<>();
        if (ids.isEmpty()) {
            return result;
        }
        for (Object[] row : orderItemRepository.sumQuantityByVariant(ids, statuses)) {
            result.put(key((Long) row[0], (Long) row[1], (Long) row[2]), ((Number) row[3]).longValue());
        }
        return result;
    }

    private static String key(Long productId, Long sizeId, Long colorId) {
        return productId + ":" + sizeId + ":" + colorId;
    }
}
