package com.webstore.web;

import com.webstore.domain.NamedEntity;
import com.webstore.dto.LookupRequest;
import com.webstore.exception.ApiException;
import com.webstore.repository.LookupRepository;
import com.webstore.security.Authorities;
import com.webstore.util.Slugs;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Shared CRUD endpoints for the lookup tables; subclasses only map their extra fields. */
public abstract class LookupController<E extends NamedEntity> {

    private final LookupRepository<E> repository;
    private final String label;

    protected LookupController(LookupRepository<E> repository, String label) {
        this.repository = repository;
        this.label = label;
    }

    protected abstract E newEntity();

    protected void applyExtra(E entity, LookupRequest request) {
    }

    protected Sort sort() {
        return Sort.by("name");
    }

    @GetMapping
    @Operation(summary = "List all entries (public)")
    public List<E> list() {
        return repository.findAll(sort());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one entry by id (public)")
    public E get(@PathVariable Long id) {
        return find(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Create an entry (ADMIN, ADVANCED_USER, SIMPLE_USER)")
    public E create(@Valid @RequestBody LookupRequest request) {
        if (repository.existsBySlug(Slugs.of(request.name()))) {
            throw ApiException.conflict(label + " '" + request.name() + "' already exists");
        }
        E entity = newEntity();
        entity.setName(request.name());
        applyExtra(entity, request);
        return repository.save(entity);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Update an entry (ADMIN, ADVANCED_USER, SIMPLE_USER)")
    public E update(@PathVariable Long id, @Valid @RequestBody LookupRequest request) {
        E entity = find(id);
        if (repository.existsBySlugAndIdNot(Slugs.of(request.name()), id)) {
            throw ApiException.conflict(label + " '" + request.name() + "' already exists");
        }
        entity.setName(request.name());
        applyExtra(entity, request);
        return repository.save(entity);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(Authorities.ADMIN_OR_ADVANCED)
    @Operation(summary = "Delete an entry that is not used by any product (ADMIN, ADVANCED_USER)")
    public void delete(@PathVariable Long id) {
        repository.delete(find(id));
        repository.flush();
    }

    private E find(Long id) {
        return repository.findById(id).orElseThrow(() -> ApiException.notFound(label + " " + id + " not found"));
    }
}
