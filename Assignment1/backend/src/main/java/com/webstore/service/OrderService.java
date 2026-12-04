package com.webstore.service;

import com.webstore.domain.Client;
import com.webstore.domain.Order;
import com.webstore.domain.OrderItem;
import com.webstore.domain.OrderStatus;
import com.webstore.domain.Product;
import com.webstore.domain.ProductVariant;
import com.webstore.domain.Role;
import com.webstore.dto.OrderItemRequest;
import com.webstore.dto.OrderRequest;
import com.webstore.dto.OrderResponse;
import com.webstore.dto.PageResponse;
import com.webstore.exception.ApiException;
import com.webstore.repository.ClientRepository;
import com.webstore.repository.OrderRepository;
import com.webstore.repository.ProductRepository;
import com.webstore.security.CurrentUser;
import com.webstore.util.Prices;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ClientRepository clientRepository;
    private final StockService stockService;
    private final DiscountService discountService;
    private final CurrentUser currentUser;

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository,
                        ClientRepository clientRepository, StockService stockService,
                        DiscountService discountService, CurrentUser currentUser) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.clientRepository = clientRepository;
        this.stockService = stockService;
        this.discountService = discountService;
        this.currentUser = currentUser;
    }

    @Transactional
    public OrderResponse place(OrderRequest request) {
        Client client = clientRepository.findByUserId(currentUser.id())
                .orElseThrow(() -> ApiException.badRequest("Only customers with a client profile can place orders"));

        // Merge repeated lines for the same product, size and color into one quantity.
        Map<VariantKey, Integer> quantities = new LinkedHashMap<>();
        for (OrderItemRequest item : request.items()) {
            quantities.merge(new VariantKey(item.productId(), item.sizeId(), item.colorId()), item.quantity(), Integer::sum);
        }
        Set<Long> productIds = quantities.keySet().stream().map(VariantKey::productId).collect(Collectors.toSet());

        // Lock the product rows (SELECT ... FOR UPDATE) so concurrent orders cannot oversell the same stock.
        Map<Long, Product> products = productRepository.findAllByIdForUpdate(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        for (Long productId : productIds) {
            if (!products.containsKey(productId)) {
                throw ApiException.notFound("Product " + productId + " not found");
            }
        }

        Map<Long, ProductStock> stock = stockService.levelsOf(products.values());
        Map<Long, BigDecimal> discounts = discountService.activePercentages(productIds);

        Order order = new Order();
        order.setClient(client);
        order.setStatus(OrderStatus.PENDING);
        String address = request.shippingAddress();
        order.setShippingAddress(address == null || address.isBlank() ? client.getFullAddress() : address.trim());

        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<VariantKey, Integer> entry : quantities.entrySet()) {
            VariantKey key = entry.getKey();
            Product product = products.get(key.productId());
            int quantity = entry.getValue();
            if (!product.isActive()) {
                throw ApiException.badRequest("Product '" + product.getName() + "' is no longer available");
            }
            ProductVariant variant = product.findVariant(key.sizeId(), key.colorId())
                    .orElseThrow(() -> ApiException.badRequest("'" + product.getName()
                            + "' is not sold in size " + key.sizeId() + " and color " + key.colorId()));
            long available = stock.get(product.getId()).forVariant(key.sizeId(), key.colorId())
                    .orElseThrow().availableQuantity();
            if (quantity > available) {
                throw ApiException.conflict("Insufficient stock for '" + product.getName() + "' (" + variant.label()
                        + "): requested " + quantity + ", available " + available);
            }
            // The discount active right now is frozen into the order item.
            BigDecimal discount = discounts.getOrDefault(product.getId(), BigDecimal.ZERO);
            BigDecimal finalPrice = Prices.applyDiscount(product.getPrice(), discount);
            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setSize(variant.getSize());
            item.setColor(variant.getColor());
            item.setQuantity(quantity);
            item.setUnitPrice(finalPrice);
            item.setDiscountPercentage(discount);
            item.setLineTotal(finalPrice.multiply(BigDecimal.valueOf(quantity)));
            order.addItem(item);
            total = total.add(item.getLineTotal());
        }
        order.setTotalAmount(total);
        return OrderResponse.from(orderRepository.save(order));
    }

    public List<OrderResponse> myOrders() {
        Client client = currentClient();
        return orderRepository.findByClientIdOrderByCreatedAtDesc(client.getId()).stream()
                .map(OrderResponse::from)
                .toList();
    }

    public List<OrderResponse> forClient(Long clientId) {
        if (!clientRepository.existsById(clientId)) {
            throw ApiException.notFound("Client " + clientId + " not found");
        }
        return orderRepository.findByClientIdOrderByCreatedAtDesc(clientId).stream()
                .map(OrderResponse::from)
                .toList();
    }

    public PageResponse<OrderResponse> list(OrderStatus status, Long clientId, LocalDate from, LocalDate to,
                                            int page, int pageSize) {
        if (page < 0 || pageSize < 1 || pageSize > 100) {
            throw ApiException.badRequest("page must be >= 0 and page_size between 1 and 100");
        }
        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (clientId != null) {
                predicates.add(cb.equal(root.get("client").get("id"), clientId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from.atStartOfDay()));
            }
            if (to != null) {
                predicates.add(cb.lessThan(root.get("createdAt"), to.plusDays(1).atStartOfDay()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Page<Order> result = orderRepository.findAll(spec,
                PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        return PageResponse.of(result, result.getContent().stream().map(OrderResponse::from).toList());
    }

    public OrderResponse get(Long id) {
        Order order = find(id);
        assertCanView(order);
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus next) {
        Order order = find(id);
        transition(order, next);
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse cancelOwn(Long id) {
        Order order = find(id);
        if (!order.getClient().getId().equals(currentClient().getId())) {
            throw ApiException.notFound("Order " + id + " not found");
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw ApiException.badRequest("Only pending orders can be cancelled by the customer");
        }
        transition(order, OrderStatus.CANCELLED);
        return OrderResponse.from(order);
    }

    private void transition(Order order, OrderStatus next) {
        if (order.getStatus() == next) {
            throw ApiException.badRequest("Order is already " + next);
        }
        if (!order.getStatus().canTransitionTo(next)) {
            throw ApiException.badRequest("Cannot change order status from " + order.getStatus() + " to " + next);
        }
        order.setStatus(next);
    }

    private void assertCanView(Order order) {
        if (currentUser.isAdmin()) {
            return;
        }
        if (currentUser.hasAnyRole(Role.CUSTOMER)) {
            Client client = currentClient();
            if (order.getClient().getId().equals(client.getId())) {
                return;
            }
            // 404 instead of 403 so customers cannot discover other clients' order ids.
            throw ApiException.notFound("Order " + order.getId() + " not found");
        }
        throw ApiException.forbidden("You do not have permission to view orders");
    }

    private Client currentClient() {
        return clientRepository.findByUserId(currentUser.id())
                .orElseThrow(() -> ApiException.badRequest("No client profile is linked to this account"));
    }

    private Order find(Long id) {
        return orderRepository.findById(id).orElseThrow(() -> ApiException.notFound("Order " + id + " not found"));
    }

    /** One product in one size and color, the unit that has its own stock. */
    private record VariantKey(Long productId, Long sizeId, Long colorId) {
    }
}
