package com.webstore;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

class RoleAccessApiTest extends ApiTestSupport {

    private static final String NEW_PRODUCT = """
            {"sku":"TEST-001","name":"Test Shirt","description":"Created in a test","price":19.99,
             "initialQuantity":10,"genderId":1,"categoryId":1,"brandId":1,"sizeId":1,"colorId":1}
            """;

    @Test
    void anonymousCannotCreateProducts() throws Exception {
        mvc.perform(json(post("/api/products"), null, NEW_PRODUCT))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerCannotCreateProducts() throws Exception {
        mvc.perform(json(post("/api/products"), john(), NEW_PRODUCT))
                .andExpect(status().isForbidden());
    }

    @Test
    void simpleUserCanManageButNotDeleteProducts() throws Exception {
        String body = read(json(post("/api/products"), simple(), NEW_PRODUCT));
        long id = ((Number) JsonPath.read(body, "$.id")).longValue();
        mvc.perform(json(patch("/api/products/{id}/stock", id), simple(), "{\"adjustment\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.initial_quantity").value(15));
        mvc.perform(delete("/api/products/{id}", id).header("Authorization", simple()))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/products/{id}", id).header("Authorization", advanced()))
                .andExpect(status().isOk());
    }

    @Test
    void reportsAreLimitedToAdminAndAdvancedUsers() throws Exception {
        mvc.perform(get("/api/reports/summary").header("Authorization", simple()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/reports/summary").header("Authorization", advanced()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/reports/summary").header("Authorization", admin()))
                .andExpect(status().isOk());
    }

    @Test
    void ordersAreVisibleToAdminAndAdvancedOnly() throws Exception {
        mvc.perform(get("/api/orders").header("Authorization", simple()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/orders").header("Authorization", advanced()))
                .andExpect(status().isOk());
    }

    @Test
    void onlyAdminCanApplyDiscounts() throws Exception {
        String discount = "{\"percentage\":10,\"description\":\"Test\"}";
        mvc.perform(json(post("/api/products/1/discounts"), advanced(), discount))
                .andExpect(status().isForbidden());
        mvc.perform(json(post("/api/products/1/discounts"), admin(), discount))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentlyActive").value(true));
    }

    @Test
    void onlyAdminManagesUsers() throws Exception {
        mvc.perform(get("/api/users").header("Authorization", advanced()))
                .andExpect(status().isForbidden());
        mvc.perform(json(post("/api/users"), admin(),
                        "{\"username\":\"clerk\",\"email\":\"clerk@webstore.com\",\"password\":\"clerk123\",\"role\":\"SIMPLE_USER\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("SIMPLE_USER"));
    }

    @Test
    void lookupsCanBeCreatedByStaffAndProtectedWhenInUse() throws Exception {
        mvc.perform(json(post("/api/categories"), simple(), "{\"name\":\"Hats\",\"description\":\"Caps and beanies\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("hats"));
        mvc.perform(json(post("/api/categories"), simple(), "{\"name\":\"hats\"}"))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/categories/1").header("Authorization", admin()))
                .andExpect(status().isConflict());
    }
}
