package com.webstore.web;

import com.webstore.domain.Color;
import com.webstore.dto.LookupRequest;
import com.webstore.repository.ColorRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/colors")
@Tag(name = "Colors")
public class ColorController extends LookupController<Color> {

    public ColorController(ColorRepository repository) {
        super(repository, "Color");
    }

    @Override
    protected Color newEntity() {
        return new Color();
    }

    @Override
    protected void applyExtra(Color entity, LookupRequest request) {
        entity.setHexCode(request.hexCode());
    }
}
