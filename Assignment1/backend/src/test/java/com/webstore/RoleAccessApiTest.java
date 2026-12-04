package com.webstore;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

/** There are two roles: ADMIN runs the store, CUSTOMER shops. */
class RoleAccessApiTest extends ApiTestSupport {

    private static final String NEW_PRODUCT = """
            {"sku":"TEST-001","name":"Test Shirt","description":"Created in a test","price":19.99,
             "genderId":1,"categoryId":1,"brandId":1,
             "variants":[{"sizeId":1,"colorId":1,"initialQuantity":10},{"sizeId":2,"colorId":1,"initialQuantity":4}]}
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
    void adminManagesProducts() throws Exception {
        String body = read(json(post("/api/products"), admin(), NEW_PRODUCT));
        long id = ((Number) JsonPath.read(body, "$.id")).longValue();
        mvc.perform(json(patch("/api/products/{id}/stock", id), admin(), "{\"sizeId\":1,\"colorId\":1,\"adjustment\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.initial_quantity").value(19))
                .andExpect(jsonPath("$.variants.length()").value(2));
        mvc.perform(delete("/api/products/{id}", id).header("Authorization", john()))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/products/{id}", id).header("Authorization", admin()))
                .andExpect(status().isOk());
    }

    @Test
    void reportsAreAdminOnly() throws Exception {
        mvc.perform(get("/api/reports/summary").header("Authorization", john()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/reports/summary").header("Authorization", admin()))
                .andExpect(status().isOk());
    }

    @Test
    void allOrdersAreVisibleToAdminOnly() throws Exception {
        mvc.perform(get("/api/orders").header("Authorization", john()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/orders").header("Authorization", admin()))
                .andExpect(status().isOk());
    }

    @Test
    void onlyAdminCanApplyDiscounts() throws Exception {
        String discount = "{\"percentage\":10,\"description\":\"Test\"}";
        mvc.perform(json(post("/api/products/1/discounts"), john(), discount))
                .andExpect(status().isForbidden());
        mvc.perform(json(post("/api/products/1/discounts"), admin(), discount))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentlyActive").value(true));
    }

    @Test
    void onlyAdminManagesUsers() throws Exception {
        mvc.perform(get("/api/users").header("Authorization", john()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/roles").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        String body = mvc.perform(json(post("/api/users"), admin(),
                        "{\"username\":\"manager\",\"email\":\"manager@webstore.com\",\"password\":\"manager123\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(body, "$.id")).longValue();
        // The second admin can log in and use admin endpoints.
        mvc.perform(get("/api/reports/summary").header("Authorization", bearer("manager", "manager123")))
                .andExpect(status().isOk());
        // A role field in an update is ignored: roles are fixed once the user exists.
        mvc.perform(json(put("/api/users/{id}", id), admin(), "{\"role\":\"CUSTOMER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void onlyTheTwoRolesExist() throws Exception {
        mvc.perform(json(post("/api/users"), admin(),
                        "{\"username\":\"clerk\",\"email\":\"clerk@webstore.com\",\"password\":\"clerk123\",\"role\":\"SIMPLE_USER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown role 'SIMPLE_USER'. Use ADMIN or CUSTOMER"));
    }

    @Test
    void lookupsCanBeCreatedByAdminAndProtectedWhenInUse() throws Exception {
        mvc.perform(json(post("/api/categories"), admin(), "{\"name\":\"Hats\",\"description\":\"Caps and beanies\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("hats"));
        mvc.perform(json(post("/api/categories"), admin(), "{\"name\":\"hats\"}"))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/categories/1").header("Authorization", admin()))
                .andExpect(status().isConflict());
    }
}
