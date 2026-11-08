package com.webstore.web;

import com.webstore.domain.Brand;
import com.webstore.dto.LookupRequest;
import com.webstore.repository.BrandRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/brands")
@Tag(name = "Brands")
public class BrandController extends LookupController<Brand> {

    public BrandController(BrandRepository repository) {
        super(repository, "Brand");
    }

    @Override
    protected Brand newEntity() {
        return new Brand();
    }

    @Override
    protected void applyExtra(Brand entity, LookupRequest request) {
        entity.setDescription(request.description());
    }
}
