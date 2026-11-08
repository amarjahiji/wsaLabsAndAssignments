package com.webstore;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

class OrderFlowApiTest extends ApiTestSupport {

    @Test
    void placingAndConfirmingAnOrderUpdatesRealTimeQuantity() throws Exception {
        long productId = productIdBySku("HM-JKT-C-RED-S");
        String body = read(json(post("/api/orders"), john(),
                "{\"items\":[{\"productId\":%d,\"quantity\":2}]}".formatted(productId)));
        long orderId = ((Number) JsonPath.read(body, "$.id")).longValue();
        mvc.perform(get("/api/orders/{id}", orderId).header("Authorization", john()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(59.98));

        mvc.perform(get("/api/products/{id}/quantity", productId))
                .andExpect(jsonPath("$.sold_quantity").value(1))
                .andExpect(jsonPath("$.reserved_quantity").value(2))
                .andExpect(jsonPath("$.current_quantity").value(24))
                .andExpect(jsonPath("$.available_quantity").value(22));

        mvc.perform(json(patch("/api/orders/{id}/status", orderId), admin(), "{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mvc.perform(get("/api/products/{id}/quantity", productId))
                .andExpect(jsonPath("$.sold_quantity").value(3))
                .andExpect(jsonPath("$.current_quantity").value(22));
    }

    @Test
    void orderingMoreThanAvailableReturns409() throws Exception {
        long productId = productIdBySku("NIKE-JKT-W-BLK-M");
        mvc.perform(json(post("/api/orders"), john(), "{\"items\":[{\"productId\":%d,\"quantity\":5}]}".formatted(productId)))
                .andExpect(status().isConflict());
    }

    @Test
    void orderUsesDiscountedPrice() throws Exception {
        long productId = productIdBySku("TH-JKT-M-NVY-XL");
        mvc.perform(json(post("/api/orders"), emma(), "{\"items\":[{\"productId\":%d,\"quantity\":1}]}".formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].unitPrice").value(141.75))
                .andExpect(jsonPath("$.items[0].discountPercentage").value(25.00))
                .andExpect(jsonPath("$.totalAmount").value(141.75));
    }

    @Test
    void customerCannotSeeAnotherCustomersOrder() throws Exception {
        String emmaOrders = read(get("/api/orders/my").header("Authorization", emma()));
        long emmaOrderId = ((Number) JsonPath.read(emmaOrders, "$[0].id")).longValue();
        mvc.perform(get("/api/orders/{id}", emmaOrderId).header("Authorization", john()))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidStatusTransitionIsRejected() throws Exception {
        long productId = productIdBySku("NIKE-TS-M-BLK-M");
        String body = read(json(post("/api/orders"), john(), "{\"items\":[{\"productId\":%d,\"quantity\":1}]}".formatted(productId)));
        long orderId = ((Number) JsonPath.read(body, "$.id")).longValue();
        mvc.perform(json(patch("/api/orders/{id}/status", orderId), advanced(), "{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void customerCanCancelOwnPendingOrder() throws Exception {
        long productId = productIdBySku("NIKE-TS-M-BLK-M");
        String body = read(json(post("/api/orders"), john(), "{\"items\":[{\"productId\":%d,\"quantity\":1}]}".formatted(productId)));
        long orderId = ((Number) JsonPath.read(body, "$.id")).longValue();
        mvc.perform(post("/api/orders/{id}/cancel", orderId).header("Authorization", john()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void staffCanFilterOrdersByStatus() throws Exception {
        mvc.perform(get("/api/orders").param("status", "PENDING").header("Authorization", advanced()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void emptyOrderIsInvalid() throws Exception {
        mvc.perform(json(post("/api/orders"), john(), "{\"items\":[]}"))
                .andExpect(status().isBadRequest());
    }
}
