package com.webstore;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class ProductSearchApiTest extends ApiTestSupport {

    @Test
    void filtersByGenderAndCategory() throws Exception {
        mvc.perform(get("/api/products/search").param("gender", "men").param("category", "jackets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].gender.slug", everyItem(org.hamcrest.Matchers.is("men"))))
                .andExpect(jsonPath("$.content[*].category.slug", everyItem(org.hamcrest.Matchers.is("jackets"))));
    }

    @Test
    void combinesAllFiltersFromTheAssignmentExample() throws Exception {
        mvc.perform(get("/api/products/search")
                        .param("gender", "women").param("brand", "tommy_hilfiger").param("size", "M")
                        .param("color", "red").param("price_min", "20").param("price_max", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].sku").value("TH-SHT-W-RED-M"));
    }

    @Test
    void filtersByPriceRange() throws Exception {
        mvc.perform(get("/api/products/search").param("price_min", "50").param("price_max", "200").param("page_size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(9))
                .andExpect(jsonPath("$.content[*].price", everyItem(greaterThanOrEqualTo(50.0))))
                .andExpect(jsonPath("$.content[*].price", everyItem(lessThanOrEqualTo(200.0))));
    }

    @Test
    void acceptsMultipleValuesPerFilter() throws Exception {
        // XS: two kids products. XL: the puffer, plus Levi's 501 and the Puma hoodie, which also come in XL.
        mvc.perform(get("/api/products/search").param("size", "XS,XL").param("page_size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(5));
    }

    @Test
    void filtersByAvailability() throws Exception {
        mvc.perform(get("/api/products/search").param("availability", "out_of_stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].sku").value("ADI-TS-C-BLU-S"))
                .andExpect(jsonPath("$.content[0].inStock").value(false));
        mvc.perform(get("/api/products/search").param("availability", "in_stock"))
                .andExpect(jsonPath("$.totalElements").value(17));
    }

    @Test
    void sortsAndPaginates() throws Exception {
        mvc.perform(get("/api/products").param("sort_by", "price").param("direction", "desc").param("page_size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.content[0].sku").value("TH-JKT-M-NVY-XL"))
                .andExpect(jsonPath("$.totalPages").value(4));
    }

    @Test
    void appliesActiveDiscountToFinalPrice() throws Exception {
        mvc.perform(get("/api/products/{id}", productIdBySku("TH-JKT-M-NVY-XL")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(189.00))
                .andExpect(jsonPath("$.discountPercentage").value(25.00))
                .andExpect(jsonPath("$.finalPrice").value(141.75));
    }

    @Test
    void rejectsInvalidPriceRange() throws Exception {
        mvc.perform(get("/api/products/search").param("price_min", "100").param("price_max", "10"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void quantityIsInitialMinusSoldInConfirmedOrders() throws Exception {
        mvc.perform(get("/api/products/{id}/quantity", productIdBySku("NIKE-TS-M-BLK-M")))
                .andExpect(status().isOk())
                // Totals over all five variants: 120 + 80 + 100 + 60 + 50.
                .andExpect(jsonPath("$.initial_quantity").value(410))
                .andExpect(jsonPath("$.sold_quantity").value(8))
                .andExpect(jsonPath("$.current_quantity").value(402))
                // The seeded orders bought M / Black.
                .andExpect(jsonPath("$.variants[?(@.size == 'M' && @.color == 'Black')].initial_quantity").value(120))
                .andExpect(jsonPath("$.variants[?(@.size == 'M' && @.color == 'Black')].current_quantity").value(112))
                .andExpect(jsonPath("$.variants[?(@.size == 'S' && @.color == 'Black')].sold_quantity").value(0));
        mvc.perform(get("/api/products/{id}/quantity", productIdBySku("ADI-TS-C-BLU-S")))
                .andExpect(jsonPath("$.current_quantity").value(0))
                .andExpect(jsonPath("$.in_stock").value(false));
    }

    @Test
    void unknownProductReturns404() throws Exception {
        mvc.perform(get("/api/products/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Product 999999 not found"));
    }
}
