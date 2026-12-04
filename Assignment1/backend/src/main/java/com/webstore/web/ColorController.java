package com.webstore.web;

import com.webstore.dto.ColorRequest;
import com.webstore.dto.ColorResponse;
import com.webstore.security.Authorities;
import com.webstore.service.ColorService;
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
@Tag(name = "Colors")
public class ColorController {

    private final ColorService colorService;

    public ColorController(ColorService colorService) {
        this.colorService = colorService;
    }

    @GetMapping("/api/colors")
    @Operation(summary = "List all colors (public)")
    public List<ColorResponse> list() {
        return colorService.list();
    }

    @GetMapping("/api/colors/{id}")
    @Operation(summary = "Get one color by id (public)")
    public ColorResponse get(@PathVariable Long id) {
        return colorService.get(id);
    }

    @PostMapping("/api/colors")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Create a color (ADMIN, ADVANCED_USER, SIMPLE_USER)")
    public ColorResponse create(@Valid @RequestBody ColorRequest request) {
        return colorService.create(request);
    }

    @PutMapping("/api/colors/{id}")
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Update a color (ADMIN, ADVANCED_USER, SIMPLE_USER)")
    public ColorResponse update(@PathVariable Long id, @Valid @RequestBody ColorRequest request) {
        return colorService.update(id, request);
    }

    @DeleteMapping("/api/colors/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(Authorities.ADMIN_OR_ADVANCED)
    @Operation(summary = "Delete a color that no product uses (ADMIN, ADVANCED_USER)")
    public void delete(@PathVariable Long id) {
        colorService.delete(id);
    }
}
