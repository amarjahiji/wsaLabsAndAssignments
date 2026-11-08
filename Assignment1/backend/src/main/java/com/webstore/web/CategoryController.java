package com.webstore.web;

import com.webstore.domain.Category;
import com.webstore.dto.LookupRequest;
import com.webstore.repository.CategoryRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categories")
public class CategoryController extends LookupController<Category> {

    public CategoryController(CategoryRepository repository) {
        super(repository, "Category");
    }

    @Override
    protected Category newEntity() {
        return new Category();
    }

    @Override
    protected void applyExtra(Category entity, LookupRequest request) {
        entity.setDescription(request.description());
    }
}
