package com.webstore.service;

import com.webstore.domain.Size;
import com.webstore.dto.SizeRequest;
import com.webstore.dto.SizeResponse;
import com.webstore.exception.ApiException;
import com.webstore.repository.ProductVariantRepository;
import com.webstore.repository.SizeRepository;
import com.webstore.util.Slugs;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SizeService {

    private final SizeRepository sizeRepository;
    private final ProductVariantRepository productVariantRepository;

    public SizeService(SizeRepository sizeRepository, ProductVariantRepository productVariantRepository) {
        this.sizeRepository = sizeRepository;
        this.productVariantRepository = productVariantRepository;
    }

    public List<SizeResponse> list() {
        return sizeRepository.findAllByOrderBySortOrderAscNameAsc().stream().map(SizeResponse::from).toList();
    }

    public SizeResponse get(Long id) {
        return SizeResponse.from(find(id));
    }

    @Transactional
    public SizeResponse create(SizeRequest request) {
        if (sizeRepository.existsBySlug(Slugs.of(request.name()))) {
            throw ApiException.conflict("Size '" + request.name() + "' already exists");
        }
        Size size = new Size();
        size.setName(request.name());
        size.setSortOrder(request.sortOrder());
        return SizeResponse.from(sizeRepository.save(size));
    }

    @Transactional
    public SizeResponse update(Long id, SizeRequest request) {
        Size size = find(id);
        if (sizeRepository.existsBySlugAndIdNot(Slugs.of(request.name()), id)) {
            throw ApiException.conflict("Size '" + request.name() + "' already exists");
        }
        size.setName(request.name());
        size.setSortOrder(request.sortOrder());
        return SizeResponse.from(size);
    }

    @Transactional
    public void delete(Long id) {
        Size size = find(id);
        long products = productVariantRepository.countBySizeId(id);
        if (products > 0) {
            throw ApiException.conflict("Size '" + size.getName() + "' is used by " + products
                    + " product variant(s) and cannot be deleted");
        }
        sizeRepository.delete(size);
    }

    private Size find(Long id) {
        return sizeRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Size " + id + " not found"));
    }
}
