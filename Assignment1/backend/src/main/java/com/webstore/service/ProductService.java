package com.webstore.service;

import com.webstore.domain.Color;
import com.webstore.domain.Product;
import com.webstore.domain.ProductVariant;
import com.webstore.domain.Size;
import com.webstore.dto.LookupRef;
import com.webstore.dto.MessageResponse;
import com.webstore.dto.PageResponse;
import com.webstore.dto.ProductRequest;
import com.webstore.dto.ProductResponse;
import com.webstore.dto.ProductSearchCriteria;
import com.webstore.dto.QuantityResponse;
import com.webstore.dto.StockUpdateRequest;
import com.webstore.dto.VariantRequest;
import com.webstore.dto.VariantResponse;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
        // Deactivated products are only listed for admins, and only when they ask for them.
        boolean includeInactive = criteria.includeInactive() && currentUser.isAdmin();
        Page<Product> result = productRepository.findAll(ProductSpecifications.matching(criteria, includeInactive),
                PageRequest.of(page, pageSize, sort));
        return PageResponse.of(result, toResponses(result.getContent()));
    }

    public ProductResponse get(Long id) {
        Product product = find(id);
        if (!product.isActive() && !currentUser.isAdmin()) {
            throw ApiException.notFound("Product " + id + " not found");
        }
        return toResponse(product);
    }

    public QuantityResponse quantity(Long id) {
        Product product = find(id);
        ProductStock stock = stockService.levelOf(product);
        StockLevel total = stock.total();
        List<QuantityResponse.VariantQuantity> variants = stock.variants().stream()
                .map(v -> new QuantityResponse.VariantQuantity(v.variant().getSize().getName(),
                        v.variant().getColor().getName(), v.level().initialQuantity(), v.level().soldQuantity(),
                        v.level().currentQuantity(), v.level().reservedQuantity(), v.level().availableQuantity(),
                        v.level().inStock()))
                .toList();
        return new QuantityResponse(product.getId(), product.getName(), total.initialQuantity(), total.soldQuantity(),
                total.currentQuantity(), total.reservedQuantity(), total.availableQuantity(), total.inStock(), variants);
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        if (productRepository.existsBySku(request.sku().trim())) {
            throw ApiException.conflict("A product with SKU '" + request.sku() + "' already exists");
        }
        Product product = new Product();
        apply(product, request, new ProductStock(List.of()));
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = find(id);
        if (productRepository.existsBySkuAndIdNot(request.sku().trim(), id)) {
            throw ApiException.conflict("A product with SKU '" + request.sku() + "' already exists");
        }
        apply(product, request, stockService.levelOf(product));
        return toResponse(product);
    }

    /** Adds or removes units of one size and color. */
    @Transactional
    public QuantityResponse adjustStock(Long id, StockUpdateRequest request) {
        Product product = find(id);
        ProductVariant variant = product.findVariant(request.sizeId(), request.colorId())
                .orElseThrow(() -> ApiException.badRequest("Product " + id + " has no variant with size "
                        + request.sizeId() + " and color " + request.colorId()));
        StockLevel level = stockService.levelOf(product).forVariant(request.sizeId(), request.colorId()).orElseThrow();
        long updated = (long) variant.getInitialQuantity() + request.adjustment();
        if (updated < level.committedQuantity()) {
            throw ApiException.badRequest("Stock of " + variant.label() + " cannot go below the "
                    + level.committedQuantity() + " units already sold or reserved");
        }
        if (updated > Integer.MAX_VALUE) {
            throw ApiException.badRequest("Stock value is too large");
        }
        variant.setInitialQuantity((int) updated);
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
        Map<Long, ProductStock> stock = stockService.levelsOf(products);
        Map<Long, BigDecimal> discounts = discountService.activePercentages(ids);
        return products.stream()
                .map(p -> toResponse(p, stock.get(p.getId()), discounts.getOrDefault(p.getId(), BigDecimal.ZERO)))
                .toList();
    }

    public ProductResponse toResponse(Product product) {
        return toResponses(List.of(product)).getFirst();
    }

    private ProductResponse toResponse(Product p, ProductStock stock, BigDecimal discount) {
        StockLevel total = stock.total();
        List<LookupRef> sizes = p.getVariants().stream().map(v -> v.getSize()).distinct().map(LookupRef::from).toList();
        List<LookupRef> colors = p.getVariants().stream().map(v -> v.getColor()).distinct()
                .sorted(Comparator.comparing(Color::getName)).map(LookupRef::from).toList();
        List<VariantResponse> variants = stock.variants().stream()
                .map(v -> VariantResponse.from(v.variant(), v.level()))
                .toList();
        return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getDescription(), p.getPrice(), discount,
                Prices.applyDiscount(p.getPrice(), discount), LookupRef.from(p.getGender()),
                LookupRef.from(p.getCategory()), LookupRef.from(p.getBrand()), sizes, colors, variants,
                total.initialQuantity(), total.soldQuantity(), total.currentQuantity(), total.availableQuantity(),
                total.inStock(), p.getImageUrl(), p.isActive(), p.getCreatedAt());
    }

    private void apply(Product product, ProductRequest request, ProductStock stock) {
        product.setSku(request.sku().trim());
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setGender(genderRepository.findById(request.genderId())
                .orElseThrow(() -> ApiException.badRequest("Gender " + request.genderId() + " does not exist")));
        product.setCategory(categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> ApiException.badRequest("Category " + request.categoryId() + " does not exist")));
        product.setBrand(brandRepository.findById(request.brandId())
                .orElseThrow(() -> ApiException.badRequest("Brand " + request.brandId() + " does not exist")));
        applyVariants(product, request.variants(), stock);
        product.setImageUrl(request.imageUrl());
        if (request.active() != null) {
            product.setActive(request.active());
        }
    }

    /**
     * Makes the product's variants match the request: new combinations are added, existing ones get the new
     * quantity, missing ones are removed. Stock can't go below what customers already bought or reserved,
     * and a variant with sold or reserved units can't be removed.
     */
    private void applyVariants(Product product, List<VariantRequest> requested, ProductStock stock) {
        Set<String> seen = new HashSet<>();
        List<Size> sizes = new ArrayList<>();
        List<Color> colors = new ArrayList<>();
        for (VariantRequest v : requested) {
            Size size = sizeRepository.findById(v.sizeId())
                    .orElseThrow(() -> ApiException.badRequest("Size " + v.sizeId() + " does not exist"));
            Color color = colorRepository.findById(v.colorId())
                    .orElseThrow(() -> ApiException.badRequest("Color " + v.colorId() + " does not exist"));
            if (!seen.add(v.sizeId() + ":" + v.colorId())) {
                throw ApiException.badRequest(size.getName() + " / " + color.getName() + " is listed more than once");
            }
            sizes.add(size);
            colors.add(color);
        }
        for (ProductVariant existing : product.getVariants()) {
            boolean kept = requested.stream().anyMatch(v -> existing.is(v.sizeId(), v.colorId()));
            long committed = stock.forVariant(existing.getSize().getId(), existing.getColor().getId())
                    .map(StockLevel::committedQuantity).orElse(0L);
            if (!kept && committed > 0) {
                throw ApiException.badRequest(existing.label() + " has " + committed + " units sold or reserved and "
                        + "cannot be removed; set its quantity to " + committed + " to stop selling it");
            }
            if (!kept) {
                product.removeVariant(existing);
            }
        }
        for (int i = 0; i < requested.size(); i++) {
            VariantRequest v = requested.get(i);
            Optional<ProductVariant> existing = product.findVariant(v.sizeId(), v.colorId());
            if (existing.isEmpty()) {
                product.addVariant(sizes.get(i), colors.get(i), v.initialQuantity());
                continue;
            }
            long committed = stock.forVariant(v.sizeId(), v.colorId()).map(StockLevel::committedQuantity).orElse(0L);
            if (v.initialQuantity() < committed) {
                throw ApiException.badRequest("initialQuantity of " + existing.get().label() + " cannot be lower than the "
                        + committed + " units already sold or reserved");
            }
            existing.get().setInitialQuantity(v.initialQuantity());
        }
    }

    private Product find(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Product " + id + " not found"));
    }
}
