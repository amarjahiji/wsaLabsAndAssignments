package com.webstore.web;

import com.webstore.domain.Gender;
import com.webstore.repository.GenderRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/genders")
@Tag(name = "Genders")
public class GenderController extends LookupController<Gender> {

    public GenderController(GenderRepository repository) {
        super(repository, "Gender");
    }

    @Override
    protected Gender newEntity() {
        return new Gender();
    }
}
