package com.webstore.web;

import com.webstore.dto.GenderRequest;
import com.webstore.dto.GenderResponse;
import com.webstore.security.Authorities;
import com.webstore.service.GenderService;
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
@Tag(name = "Genders")
public class GenderController {

    private final GenderService genderService;

    public GenderController(GenderService genderService) {
        this.genderService = genderService;
    }

    @GetMapping("/api/genders")
    @Operation(summary = "List all genders (public)")
    public List<GenderResponse> list() {
        return genderService.list();
    }

    @GetMapping("/api/genders/{id}")
    @Operation(summary = "Get one gender by id (public)")
    public GenderResponse get(@PathVariable Long id) {
        return genderService.get(id);
    }

    @PostMapping("/api/genders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Create a gender (ADMIN, ADVANCED_USER, SIMPLE_USER)")
    public GenderResponse create(@Valid @RequestBody GenderRequest request) {
        return genderService.create(request);
    }

    @PutMapping("/api/genders/{id}")
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Update a gender (ADMIN, ADVANCED_USER, SIMPLE_USER)")
    public GenderResponse update(@PathVariable Long id, @Valid @RequestBody GenderRequest request) {
        return genderService.update(id, request);
    }

    @DeleteMapping("/api/genders/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(Authorities.ADMIN_OR_ADVANCED)
    @Operation(summary = "Delete a gender that no product uses (ADMIN, ADVANCED_USER)")
    public void delete(@PathVariable Long id) {
        genderService.delete(id);
    }
}
