package com.webstore.service;

import com.webstore.domain.Brand;
import com.webstore.dto.BrandRequest;
import com.webstore.dto.BrandResponse;
import com.webstore.exception.ApiException;
import com.webstore.repository.BrandRepository;
import com.webstore.repository.ProductRepository;
import com.webstore.util.Slugs;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BrandService {

    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;

    public BrandService(BrandRepository brandRepository, ProductRepository productRepository) {
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
    }

    public List<BrandResponse> list() {
        return brandRepository.findAllByOrderByNameAsc().stream().map(BrandResponse::from).toList();
    }

    public BrandResponse get(Long id) {
        return BrandResponse.from(find(id));
    }

    @Transactional
    public BrandResponse create(BrandRequest request) {
        if (brandRepository.existsBySlug(Slugs.of(request.name()))) {
            throw ApiException.conflict("Brand '" + request.name() + "' already exists");
        }
        Brand brand = new Brand();
        brand.setName(request.name());
        brand.setDescription(request.description());
        return BrandResponse.from(brandRepository.save(brand));
    }

    @Transactional
    public BrandResponse update(Long id, BrandRequest request) {
        Brand brand = find(id);
        if (brandRepository.existsBySlugAndIdNot(Slugs.of(request.name()), id)) {
            throw ApiException.conflict("Brand '" + request.name() + "' already exists");
        }
        brand.setName(request.name());
        brand.setDescription(request.description());
        return BrandResponse.from(brand);
    }

    @Transactional
    public void delete(Long id) {
        Brand brand = find(id);
        long products = productRepository.countByBrandId(id);
        if (products > 0) {
            throw ApiException.conflict("Brand '" + brand.getName() + "' is used by " + products
                    + " product(s) and cannot be deleted");
        }
        brandRepository.delete(brand);
    }

    private Brand find(Long id) {
        return brandRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Brand " + id + " not found"));
    }
}
