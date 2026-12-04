package com.webstore.web;

import com.webstore.dto.BrandRequest;
import com.webstore.dto.BrandResponse;
import com.webstore.security.Authorities;
import com.webstore.service.BrandService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Brands")
public class BrandController {

    private final BrandService brandService;

    public BrandController(BrandService brandService) {
        this.brandService = brandService;
    }

    @GetMapping("/api/brands")
    @Operation(summary = "List all brands (public)")
    public List<BrandResponse> list() {
        return brandService.list();
    }

    @GetMapping("/api/brands/{id}")
    @Operation(summary = "Get one brand by id (public)")
    public BrandResponse get(@PathVariable Long id) {
        return brandService.get(id);
    }

    @PostMapping("/api/brands")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Create a brand (ADMIN, ADVANCED_USER, SIMPLE_USER)")
    public BrandResponse create(@Valid @RequestBody BrandRequest request) {
        return brandService.create(request);
    }

    @PutMapping("/api/brands/{id}")
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Update a brand (ADMIN, ADVANCED_USER, SIMPLE_USER)")
    public BrandResponse update(@PathVariable Long id, @Valid @RequestBody BrandRequest request) {
        return brandService.update(id, request);
    }

    @DeleteMapping("/api/brands/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(Authorities.ADMIN_OR_ADVANCED)
    @Operation(summary = "Delete a brand that no product uses (ADMIN, ADVANCED_USER)")
    public void delete(@PathVariable Long id) {
        brandService.delete(id);
    }
}
