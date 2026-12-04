package com.webstore;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderFlowApiTest extends ApiTestSupport {

    @Test
    void placingAndConfirmingAnOrderUpdatesRealTimeQuantity() throws Exception {
        long productId = productIdBySku("HM-JKT-C-RED-S");
        String body = read(json(post("/api/orders"), john(),
                "{\"items\":[" + line("HM-JKT-C-RED-S", 2) + "]}"));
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
        mvc.perform(json(post("/api/orders"), john(), "{\"items\":[" + line("NIKE-JKT-W-BLK-M", 5) + "]}"))
                .andExpect(status().isConflict());
    }

    @Test
    void orderUsesDiscountedPrice() throws Exception {
        long productId = productIdBySku("TH-JKT-M-NVY-XL");
        mvc.perform(json(post("/api/orders"), emma(), "{\"items\":[" + line("TH-JKT-M-NVY-XL", 1) + "]}"))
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
        String body = read(json(post("/api/orders"), john(), "{\"items\":[" + line("NIKE-TS-M-BLK-M", 1) + "]}"));
        long orderId = ((Number) JsonPath.read(body, "$.id")).longValue();
        mvc.perform(json(patch("/api/orders/{id}/status", orderId), admin(), "{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void customerCanCancelOwnPendingOrder() throws Exception {
        long productId = productIdBySku("NIKE-TS-M-BLK-M");
        String body = read(json(post("/api/orders"), john(), "{\"items\":[" + line("NIKE-TS-M-BLK-M", 1) + "]}"));
        long orderId = ((Number) JsonPath.read(body, "$.id")).longValue();
        mvc.perform(post("/api/orders/{id}/cancel", orderId).header("Authorization", john()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void adminCanFilterOrdersByStatus() throws Exception {
        mvc.perform(get("/api/orders").param("status", "PENDING").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void stockIsCountedPerSizeAndColor() throws Exception {
        // Nike Dri-FIT T-Shirt: M / Black and L / White are separate stock.
        long productId = productIdBySku("NIKE-TS-M-BLK-M");
        String product = read(get("/api/products/{id}", productId));
        List<Number> m = JsonPath.read(product, "$.variants[?(@.size.name == 'M' && @.color.name == 'Black')].size.id");
        List<Number> black = JsonPath.read(product, "$.variants[?(@.size.name == 'M' && @.color.name == 'Black')].color.id");
        mvc.perform(json(post("/api/orders"), john(),
                        "{\"items\":[{\"productId\":%d,\"sizeId\":%d,\"colorId\":%d,\"quantity\":3}]}"
                                .formatted(productId, m.get(0).longValue(), black.get(0).longValue())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].size").value("M"))
                .andExpect(jsonPath("$.items[0].color").value("Black"));
        mvc.perform(get("/api/products/{id}/quantity", productId))
                .andExpect(jsonPath("$.variants[?(@.size == 'M' && @.color == 'Black')].reserved_quantity").value(3))
                .andExpect(jsonPath("$.variants[?(@.size == 'L' && @.color == 'White')].reserved_quantity").value(0))
                .andExpect(jsonPath("$.reserved_quantity").value(3));
    }

    @Test
    void orderingASizeOrColorTheProductDoesNotHaveIsRejected() throws Exception {
        // The Tommy Hilfiger puffer only comes in XL / Navy; size 1 is XS.
        long productId = productIdBySku("TH-JKT-M-NVY-XL");
        mvc.perform(json(post("/api/orders"), john(),
                        "{\"items\":[{\"productId\":%d,\"sizeId\":1,\"colorId\":1,\"quantity\":1}]}".formatted(productId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void emptyOrderIsInvalid() throws Exception {
        mvc.perform(json(post("/api/orders"), john(), "{\"items\":[]}"))
                .andExpect(status().isBadRequest());
    }
}
