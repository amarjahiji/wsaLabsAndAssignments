package com.webstore.service;

import com.webstore.domain.Discount;
import com.webstore.domain.Product;
import com.webstore.dto.DiscountRequest;
import com.webstore.dto.DiscountResponse;
import com.webstore.exception.ApiException;
import com.webstore.repository.DiscountRepository;
import com.webstore.repository.ProductRepository;
import com.webstore.security.CurrentUser;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DiscountService {

    private final DiscountRepository discountRepository;
    private final ProductRepository productRepository;
    private final CurrentUser currentUser;

    public DiscountService(DiscountRepository discountRepository, ProductRepository productRepository,
                           CurrentUser currentUser) {
        this.discountRepository = discountRepository;
        this.productRepository = productRepository;
        this.currentUser = currentUser;
    }

    /** Highest discount active today for each product; products without a discount are not in the map. */
    public Map<Long, BigDecimal> activePercentages(Collection<Long> productIds) {
        Map<Long, BigDecimal> result = new HashMap<>();
        if (productIds.isEmpty()) {
            return result;
        }
        for (Discount discount : discountRepository.findCurrentlyActive(productIds, LocalDate.now())) {
            result.merge(discount.getProduct().getId(), discount.getPercentage(), BigDecimal::max);
        }
        return result;
    }

    public List<DiscountResponse> list(boolean currentOnly) {
        LocalDate today = LocalDate.now();
        return discountRepository.findAllByOrderByIdDesc().stream()
                .filter(d -> !currentOnly || d.isCurrentlyActive(today))
                .map(DiscountResponse::from)
                .toList();
    }

    public List<DiscountResponse> forProduct(Long productId) {
        findProduct(productId);
        return discountRepository.findByProductIdOrderByStartDateDesc(productId).stream()
                .map(DiscountResponse::from)
                .toList();
    }

    public DiscountResponse get(Long id) {
        return DiscountResponse.from(find(id));
    }

    @Transactional
    public DiscountResponse create(Long productId, DiscountRequest request) {
        Discount discount = new Discount();
        discount.setProduct(findProduct(productId));
        discount.setCreatedBy(currentUser.username());
        apply(discount, request);
        return DiscountResponse.from(discountRepository.save(discount));
    }

    @Transactional
    public DiscountResponse update(Long id, DiscountRequest request) {
        Discount discount = find(id);
        apply(discount, request);
        return DiscountResponse.from(discount);
    }

    @Transactional
    public void delete(Long id) {
        discountRepository.delete(find(id));
    }

    private void apply(Discount discount, DiscountRequest request) {
        LocalDate start = request.startDate() == null ? LocalDate.now() : request.startDate();
        if (request.endDate() != null && request.endDate().isBefore(start)) {
            throw ApiException.badRequest("endDate cannot be before startDate");
        }
        discount.setPercentage(request.percentage());
        discount.setDescription(request.description());
        discount.setStartDate(start);
        discount.setEndDate(request.endDate());
        discount.setActive(request.active() == null || request.active());
    }

    private Discount find(Long id) {
        return discountRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Discount " + id + " not found"));
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Product " + id + " not found"));
    }
}
