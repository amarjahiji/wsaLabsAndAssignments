package com.webstore.service;

import com.webstore.domain.Color;
import com.webstore.dto.ColorRequest;
import com.webstore.dto.ColorResponse;
import com.webstore.exception.ApiException;
import com.webstore.repository.ColorRepository;
import com.webstore.repository.ProductVariantRepository;
import com.webstore.util.Slugs;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ColorService {

    private final ColorRepository colorRepository;
    private final ProductVariantRepository productVariantRepository;

    public ColorService(ColorRepository colorRepository, ProductVariantRepository productVariantRepository) {
        this.colorRepository = colorRepository;
        this.productVariantRepository = productVariantRepository;
    }

    public List<ColorResponse> list() {
        return colorRepository.findAllByOrderByNameAsc().stream().map(ColorResponse::from).toList();
    }

    public ColorResponse get(Long id) {
        return ColorResponse.from(find(id));
    }

    @Transactional
    public ColorResponse create(ColorRequest request) {
        if (colorRepository.existsBySlug(Slugs.of(request.name()))) {
            throw ApiException.conflict("Color '" + request.name() + "' already exists");
        }
        Color color = new Color();
        color.setName(request.name());
        color.setHexCode(request.hexCode());
        return ColorResponse.from(colorRepository.save(color));
    }

    @Transactional
    public ColorResponse update(Long id, ColorRequest request) {
        Color color = find(id);
        if (colorRepository.existsBySlugAndIdNot(Slugs.of(request.name()), id)) {
            throw ApiException.conflict("Color '" + request.name() + "' already exists");
        }
        color.setName(request.name());
        color.setHexCode(request.hexCode());
        return ColorResponse.from(color);
    }

    @Transactional
    public void delete(Long id) {
        Color color = find(id);
        long products = productVariantRepository.countByColorId(id);
        if (products > 0) {
            throw ApiException.conflict("Color '" + color.getName() + "' is used by " + products
                    + " product variant(s) and cannot be deleted");
        }
        colorRepository.delete(color);
    }

    private Color find(Long id) {
        return colorRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Color " + id + " not found"));
    }
}
