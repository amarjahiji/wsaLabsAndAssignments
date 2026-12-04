package com.webstore.service;

import com.webstore.domain.Gender;
import com.webstore.dto.GenderRequest;
import com.webstore.dto.GenderResponse;
import com.webstore.exception.ApiException;
import com.webstore.repository.GenderRepository;
import com.webstore.repository.ProductRepository;
import com.webstore.util.Slugs;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GenderService {

    private final GenderRepository genderRepository;
    private final ProductRepository productRepository;

    public GenderService(GenderRepository genderRepository, ProductRepository productRepository) {
        this.genderRepository = genderRepository;
        this.productRepository = productRepository;
    }

    public List<GenderResponse> list() {
        return genderRepository.findAllByOrderByNameAsc().stream().map(GenderResponse::from).toList();
    }

    public GenderResponse get(Long id) {
        return GenderResponse.from(find(id));
    }

    @Transactional
    public GenderResponse create(GenderRequest request) {
        if (genderRepository.existsBySlug(Slugs.of(request.name()))) {
            throw ApiException.conflict("Gender '" + request.name() + "' already exists");
        }
        Gender gender = new Gender();
        gender.setName(request.name());
        return GenderResponse.from(genderRepository.save(gender));
    }

    @Transactional
    public GenderResponse update(Long id, GenderRequest request) {
        Gender gender = find(id);
        if (genderRepository.existsBySlugAndIdNot(Slugs.of(request.name()), id)) {
            throw ApiException.conflict("Gender '" + request.name() + "' already exists");
        }
        gender.setName(request.name());
        return GenderResponse.from(gender);
    }

    @Transactional
    public void delete(Long id) {
        Gender gender = find(id);
        long products = productRepository.countByGenderId(id);
        if (products > 0) {
            throw ApiException.conflict("Gender '" + gender.getName() + "' is used by " + products
                    + " product(s) and cannot be deleted");
        }
        genderRepository.delete(gender);
    }

    private Gender find(Long id) {
        return genderRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Gender " + id + " not found"));
    }
}
