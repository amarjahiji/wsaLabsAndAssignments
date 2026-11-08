package com.webstore.web;

import com.webstore.domain.Size;
import com.webstore.dto.LookupRequest;
import com.webstore.repository.SizeRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sizes")
@Tag(name = "Sizes")
public class SizeController extends LookupController<Size> {

    public SizeController(SizeRepository repository) {
        super(repository, "Size");
    }

    @Override
    protected Size newEntity() {
        return new Size();
    }

    @Override
    protected void applyExtra(Size entity, LookupRequest request) {
        entity.setSortOrder(request.sortOrder());
    }

    @Override
    protected Sort sort() {
        return Sort.by("sortOrder", "name");
    }
}
