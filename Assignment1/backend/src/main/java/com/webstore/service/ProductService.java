package com.webstore.service;

import com.webstore.domain.Product;
import com.webstore.dto.LookupRef;
import com.webstore.dto.MessageResponse;
import com.webstore.dto.PageResponse;
import com.webstore.dto.ProductRequest;
import com.webstore.dto.ProductResponse;
import com.webstore.dto.ProductSearchCriteria;
import com.webstore.dto.QuantityResponse;
import com.webstore.dto.StockUpdateRequest;
import com.webstore.exception.ApiException;
import com.webstore.repository.BrandRepository;
import com.webstore.repository.CategoryRepository;
import com.webstore.repository.ColorRepository;
import com.webstore.repository.GenderRepository;
import com.webstore.repository.OrderItemRepository;
import com.webstore.repository.ProductRepository;
import com.webstore.repository.SizeRepository;
import com.webstore.security.CurrentUser;
import com.webstore.util.Prices;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private static final Set<String> SORT_FIELDS = Set.of("id", "name", "price", "createdAt");

    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;
    private final GenderRepository genderRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final SizeRepository sizeRepository;
    private final ColorRepository colorRepository;
    private final StockService stockService;
    private final DiscountService discountService;
    private final CurrentUser currentUser;

    public ProductService(ProductRepository productRepository, OrderItemRepository orderItemRepository,
                          GenderRepository genderRepository, CategoryRepository categoryRepository,
                          BrandRepository brandRepository, SizeRepository sizeRepository,
                          ColorRepository colorRepository, StockService stockService,
                          DiscountService discountService, CurrentUser currentUser) {
        this.productRepository = productRepository;
        this.orderItemRepository = orderItemRepository;
        this.genderRepository = genderRepository;
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.sizeRepository = sizeRepository;
        this.colorRepository = colorRepository;
        this.stockService = stockService;
        this.discountService = discountService;
        this.currentUser = currentUser;
    }

    public PageResponse<ProductResponse> search(ProductSearchCriteria criteria, int page, int pageSize,
                                                String sortBy, String direction) {
        if (criteria.priceMin() != null && criteria.priceMax() != null
                && criteria.priceMin().compareTo(criteria.priceMax()) > 0) {
            throw ApiException.badRequest("price_min cannot be greater than price_max");
        }
        if (page < 0) {
            throw ApiException.badRequest("page must be 0 or greater");
        }
        if (pageSize < 1 || pageSize > 100) {
            throw ApiException.badRequest("page_size must be between 1 and 100");
        }
        String field = "created_at".equals(sortBy) || "newest".equals(sortBy) ? "createdAt" : sortBy;
        if (!SORT_FIELDS.contains(field)) {
            throw ApiException.badRequest("sort_by must be one of: id, name, price, created_at");
        }
        Sort.Direction dir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Sort sort = Sort.by(dir, field).and(Sort.by(Sort.Direction.ASC, "id"));
        // Deactivated products are only listed for staff, and only when they ask for them.
        boolean includeInactive = criteria.includeInactive() && currentUser.isStaff();
        Page<Product> result = productRepository.findAll(ProductSpecifications.matching(criteria, includeInactive),
                PageRequest.of(page, pageSize, sort));
        return PageResponse.of(result, toResponses(result.getContent()));
    }

    public ProductResponse get(Long id) {
        Product product = find(id);
        if (!product.isActive() && !currentUser.isStaff()) {
            throw ApiException.notFound("Product " + id + " not found");
        }
        return toResponse(product);
    }

    public QuantityResponse quantity(Long id) {
        Product product = find(id);
        StockLevel level = stockService.levelOf(product);
        return new QuantityResponse(product.getId(), product.getName(), level.initialQuantity(), level.soldQuantity(),
                level.currentQuantity(), level.reservedQuantity(), level.availableQuantity(), level.inStock());
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        if (productRepository.existsBySku(request.sku().trim())) {
            throw ApiException.conflict("A product with SKU '" + request.sku() + "' already exists");
        }
        Product product = new Product();
        apply(product, request);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = find(id);
        if (productRepository.existsBySkuAndIdNot(request.sku().trim(), id)) {
            throw ApiException.conflict("A product with SKU '" + request.sku() + "' already exists");
        }
        StockLevel level = stockService.levelOf(product);
        // Stock cannot be set below what customers have already bought or reserved.
        if (request.initialQuantity() < level.committedQuantity()) {
            throw ApiException.badRequest("initialQuantity cannot be lower than the " + level.committedQuantity()
                    + " units already sold or reserved");
        }
        apply(product, request);
        return toResponse(product);
    }

    @Transactional
    public QuantityResponse adjustStock(Long id, StockUpdateRequest request) {
        Product product = find(id);
        StockLevel level = stockService.levelOf(product);
        long updated = (long) product.getInitialQuantity() + request.adjustment();
        if (updated < level.committedQuantity()) {
            throw ApiException.badRequest("Stock cannot go below the " + level.committedQuantity()
                    + " units already sold or reserved");
        }
        if (updated > Integer.MAX_VALUE) {
            throw ApiException.badRequest("Stock value is too large");
        }
        product.setInitialQuantity((int) updated);
        return quantity(id);
    }

    @Transactional
    public MessageResponse delete(Long id) {
        Product product = find(id);
        // Keep products that appear in orders so the order history stays valid.
        if (orderItemRepository.existsByProductId(id)) {
            product.setActive(false);
            return new MessageResponse("Product " + id + " is referenced by orders, so it was deactivated instead of deleted");
        }
        productRepository.delete(product);
        return new MessageResponse("Product " + id + " deleted");
    }

    /** Maps products to responses, loading stock and discounts for the whole list at once. */
    public List<ProductResponse> toResponses(List<Product> products) {
        List<Long> ids = products.stream().map(Product::getId).toList();
        Map<Long, StockLevel> levels = stockService.levelsOf(products);
        Map<Long, BigDecimal> discounts = discountService.activePercentages(ids);
        return products.stream()
                .map(p -> toResponse(p, levels.get(p.getId()), discounts.getOrDefault(p.getId(), BigDecimal.ZERO)))
                .toList();
    }

    public ProductResponse toResponse(Product product) {
        return toResponses(List.of(product)).getFirst();
    }

    private ProductResponse toResponse(Product p, StockLevel level, BigDecimal discount) {
        return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getDescription(), p.getPrice(), discount,
                Prices.applyDiscount(p.getPrice(), discount), LookupRef.from(p.getGender()),
                LookupRef.from(p.getCategory()), LookupRef.from(p.getBrand()), LookupRef.from(p.getSize()),
                LookupRef.from(p.getColor()), level.initialQuantity(), level.soldQuantity(), level.currentQuantity(),
                level.availableQuantity(), level.inStock(), p.getImageUrl(), p.isActive(), p.getCreatedAt());
    }

    private void apply(Product product, ProductRequest request) {
        product.setSku(request.sku().trim());
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setInitialQuantity(request.initialQuantity());
        product.setGender(genderRepository.findById(request.genderId())
                .orElseThrow(() -> ApiException.badRequest("Gender " + request.genderId() + " does not exist")));
        product.setCategory(categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> ApiException.badRequest("Category " + request.categoryId() + " does not exist")));
        product.setBrand(brandRepository.findById(request.brandId())
                .orElseThrow(() -> ApiException.badRequest("Brand " + request.brandId() + " does not exist")));
        product.setSize(sizeRepository.findById(request.sizeId())
                .orElseThrow(() -> ApiException.badRequest("Size " + request.sizeId() + " does not exist")));
        product.setColor(colorRepository.findById(request.colorId())
                .orElseThrow(() -> ApiException.badRequest("Color " + request.colorId() + " does not exist")));
        product.setImageUrl(request.imageUrl());
        if (request.active() != null) {
            product.setActive(request.active());
        }
    }

    private Product find(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Product " + id + " not found"));
    }
}
