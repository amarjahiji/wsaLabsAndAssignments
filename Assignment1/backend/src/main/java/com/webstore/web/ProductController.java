package com.webstore.web;

import com.webstore.dto.MessageResponse;
import com.webstore.dto.PageResponse;
import com.webstore.dto.ProductRequest;
import com.webstore.dto.ProductResponse;
import com.webstore.dto.ProductSearchCriteria;
import com.webstore.dto.ProductSearchCriteria.Availability;
import com.webstore.dto.QuantityResponse;
import com.webstore.dto.StockUpdateRequest;
import com.webstore.exception.ApiException;
import com.webstore.security.Authorities;
import com.webstore.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping({"", "/search"})
    @Operation(summary = "List / search products with combinable filters (public)",
            description = "Filters accept names (case-insensitive, spaces or underscores) or ids, comma-separated for "
                    + "multiple values, e.g. ?gender=women&brand=tommy_hilfiger&size=M,L&color=red&price_min=20"
                    + "&price_max=100&availability=in_stock")
    public PageResponse<ProductResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) String color,
            @RequestParam(name = "price_min", required = false) BigDecimal priceMin,
            @RequestParam(name = "price_max", required = false) BigDecimal priceMax,
            @RequestParam(required = false) String availability,
            @RequestParam(name = "in_stock", required = false) Boolean inStock,
            @RequestParam(name = "include_inactive", defaultValue = "false") boolean includeInactive,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(name = "page_size", defaultValue = "12") int pageSize,
            @RequestParam(name = "sort_by", defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {
        ProductSearchCriteria criteria = new ProductSearchCriteria(q, gender, category, brand, size, color, priceMin,
                priceMax, parseAvailability(availability, inStock), includeInactive);
        return productService.search(criteria, page, pageSize, sortBy, direction);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a product with price, discount and live stock (public)")
    public ProductResponse get(@PathVariable Long id) {
        return productService.get(id);
    }

    @GetMapping("/{id}/quantity")
    @Operation(summary = "Real-time quantity: initial stock minus units sold in confirmed orders (public)")
    public QuantityResponse quantity(@PathVariable Long id) {
        return productService.quantity(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Create a product (ADMIN, ADVANCED_USER, SIMPLE_USER)")
    public ProductResponse create(@Valid @RequestBody ProductRequest request) {
        return productService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Update a product (ADMIN, ADVANCED_USER, SIMPLE_USER)")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);
    }

    @PatchMapping("/{id}/stock")
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Add (positive) or remove (negative) units of stock (ADMIN, ADVANCED_USER, SIMPLE_USER)")
    public QuantityResponse adjustStock(@PathVariable Long id, @Valid @RequestBody StockUpdateRequest request) {
        return productService.adjustStock(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN_OR_ADVANCED)
    @Operation(summary = "Delete a product, or deactivate it if it was already ordered (ADMIN, ADVANCED_USER)")
    public MessageResponse delete(@PathVariable Long id) {
        return productService.delete(id);
    }

    /** Accepts availability=in_stock|out_of_stock or the shorter in_stock=true|false. */
    private Availability parseAvailability(String availability, Boolean inStock) {
        if (availability != null && !availability.isBlank()) {
            return switch (availability.trim().toLowerCase(Locale.ROOT).replace('-', '_')) {
                case "in_stock", "available", "true" -> Availability.IN_STOCK;
                case "out_of_stock", "unavailable", "false" -> Availability.OUT_OF_STOCK;
                default -> throw ApiException.badRequest("availability must be 'in_stock' or 'out_of_stock'");
            };
        }
        if (inStock != null) {
            return inStock ? Availability.IN_STOCK : Availability.OUT_OF_STOCK;
        }
        return null;
    }
}
