package com.webstore.web;

import com.webstore.dto.SizeRequest;
import com.webstore.dto.SizeResponse;
import com.webstore.security.Authorities;
import com.webstore.service.SizeService;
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
@Tag(name = "Sizes")
public class SizeController {

    private final SizeService sizeService;

    public SizeController(SizeService sizeService) {
        this.sizeService = sizeService;
    }

    @GetMapping("/api/sizes")
    @Operation(summary = "List all sizes (public)")
    public List<SizeResponse> list() {
        return sizeService.list();
    }

    @GetMapping("/api/sizes/{id}")
    @Operation(summary = "Get one size by id (public)")
    public SizeResponse get(@PathVariable Long id) {
        return sizeService.get(id);
    }

    @PostMapping("/api/sizes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.ADMIN)
    @Operation(summary = "Create a size (ADMIN)")
    public SizeResponse create(@Valid @RequestBody SizeRequest request) {
        return sizeService.create(request);
    }

    @PutMapping("/api/sizes/{id}")
    @PreAuthorize(Authorities.ADMIN)
    @Operation(summary = "Update a size (ADMIN)")
    public SizeResponse update(@PathVariable Long id, @Valid @RequestBody SizeRequest request) {
        return sizeService.update(id, request);
    }

    @DeleteMapping("/api/sizes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(Authorities.ADMIN)
    @Operation(summary = "Delete a size that no product uses (ADMIN)")
    public void delete(@PathVariable Long id) {
        sizeService.delete(id);
    }
}
