package com.webstore;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

/** A product has many sizes and colors (variants), each with its own stock. */
class ProductVariantApiTest extends ApiTestSupport {

    // Nike Dri-FIT T-Shirt (product 1): Men = 1, T-Shirts = 2, Nike = 1. Sizes XS = 1, S = 2, M = 3, L = 4.
    // Colors Black = 1, White = 2. The seeded orders bought M / Black.
    private static final String PRODUCT = """
            {"sku":"NIKE-TS-M-BLK-M","name":"Nike Dri-FIT Training T-Shirt","price":29.99,
             "genderId":1,"categoryId":2,"brandId":1,"variants":%s}
            """;

    @Test
    void variantsCanBeAddedChangedAndRemoved() throws Exception {
        // Keep M / Black, change S / Black, drop L / Black, M / White and L / White, add XS / White.
        mvc.perform(json(put("/api/products/1"), admin(), PRODUCT.formatted("""
                        [{"sizeId":3,"colorId":1,"initialQuantity":120},{"sizeId":2,"colorId":1,"initialQuantity":10},
                         {"sizeId":1,"colorId":2,"initialQuantity":7}]""")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variants.length()").value(3))
                .andExpect(jsonPath("$.variants[0].size.name").value("XS"))
                .andExpect(jsonPath("$.sizes.length()").value(3))
                .andExpect(jsonPath("$.colors.length()").value(2))
                .andExpect(jsonPath("$.initialQuantity").value(137));
    }

    @Test
    void aVariantWithSalesCannotBeRemovedOrGoBelowWhatWasSold() throws Exception {
        mvc.perform(json(put("/api/products/1"), admin(), PRODUCT.formatted("""
                        [{"sizeId":2,"colorId":1,"initialQuantity":80}]""")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("M / Black has 8 units sold or reserved")));
        mvc.perform(json(put("/api/products/1"), admin(), PRODUCT.formatted("""
                        [{"sizeId":3,"colorId":1,"initialQuantity":5}]""")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("cannot be lower than the 8 units")));
    }

    @Test
    void theSameSizeAndColorCannotBeListedTwice() throws Exception {
        mvc.perform(json(put("/api/products/1"), admin(), PRODUCT.formatted("""
                        [{"sizeId":3,"colorId":1,"initialQuantity":120},{"sizeId":3,"colorId":1,"initialQuantity":5}]""")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("M / Black is listed more than once"));
    }

    @Test
    void aProductNeedsAtLeastOneVariant() throws Exception {
        mvc.perform(json(put("/api/products/1"), admin(), PRODUCT.formatted("[]")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void stockIsAdjustedPerVariant() throws Exception {
        mvc.perform(json(patch("/api/products/1/stock"),
                        admin(), "{\"sizeId\":4,\"colorId\":2,\"adjustment\":-10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variants[?(@.size == 'L' && @.color == 'White')].initial_quantity").value(40));
        // XS / Red is not a variant of this product.
        mvc.perform(json(patch("/api/products/1/stock"),
                        admin(), "{\"sizeId\":1,\"colorId\":3,\"adjustment\":5}"))
                .andExpect(status().isBadRequest());
    }
}
