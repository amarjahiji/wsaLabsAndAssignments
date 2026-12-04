package com.webstore.web;

import com.webstore.dto.DiscountRequest;
import com.webstore.dto.DiscountResponse;
import com.webstore.security.Authorities;
import com.webstore.service.DiscountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Discounts")
public class DiscountController {

    private final DiscountService discountService;

    public DiscountController(DiscountService discountService) {
        this.discountService = discountService;
    }

    @GetMapping("/api/products/{productId}/discounts")
    @Operation(summary = "List discounts of a product (public)")
    public List<DiscountResponse> forProduct(@PathVariable Long productId) {
        return discountService.forProduct(productId);
    }

    @PostMapping("/api/products/{productId}/discounts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.ADMIN)
    @Operation(summary = "Apply a percentage discount to a product (ADMIN)")
    public DiscountResponse create(@PathVariable Long productId, @Valid @RequestBody DiscountRequest request) {
        return discountService.create(productId, request);
    }

    @GetMapping("/api/discounts")
    @PreAuthorize(Authorities.ADMIN)
    @Operation(summary = "List all discounts, optionally only currently active ones (ADMIN)")
    public List<DiscountResponse> list(@RequestParam(name = "current", defaultValue = "false") boolean current) {
        return discountService.list(current);
    }

    @GetMapping("/api/discounts/{id}")
    @PreAuthorize(Authorities.ADMIN)
    @Operation(summary = "Get a discount (ADMIN)")
    public DiscountResponse get(@PathVariable Long id) {
        return discountService.get(id);
    }

    @PutMapping("/api/discounts/{id}")
    @PreAuthorize(Authorities.ADMIN)
    @Operation(summary = "Update a discount (ADMIN)")
    public DiscountResponse update(@PathVariable Long id, @Valid @RequestBody DiscountRequest request) {
        return discountService.update(id, request);
    }

    @DeleteMapping("/api/discounts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(Authorities.ADMIN)
    @Operation(summary = "Delete a discount (ADMIN)")
    public void delete(@PathVariable Long id) {
        discountService.delete(id);
    }
}
