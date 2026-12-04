package com.webstore;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The calls the admin products page makes to lower or remove a discount. */
class DiscountApiTest extends ApiTestSupport {

    @Test
    void discountCanBeLoweredAndRemoved() throws Exception {
        long productId = 1;
        apply(productId, 20);
        mvc.perform(get("/api/products/{id}", productId))
                .andExpect(jsonPath("$.discountPercentage").value(20.0));

        // Lower to 10%: switch off the active ones, then add the new one.
        switchOffActive(productId);
        apply(productId, 10);
        mvc.perform(get("/api/products/{id}", productId))
                .andExpect(jsonPath("$.discountPercentage").value(10.0));

        // Remove: switch off the active ones. The history keeps the old rows.
        switchOffActive(productId);
        mvc.perform(get("/api/products/{id}", productId))
                .andExpect(jsonPath("$.discountPercentage").value(0));
        mvc.perform(get("/api/products/{id}/discounts", productId))
                .andExpect(jsonPath("$[?(@.currentlyActive == true)]").isEmpty());
    }

    @Test
    void discountCanBeScheduledForADateRange() throws Exception {
        long productId = 1;
        LocalDate today = LocalDate.now();
        apply(productId, 20);
        // What the page does for a future start: the current discount ends the day before.
        String body = read(get("/api/products/{id}/discounts", productId));
        List<Map<String, Object>> active = JsonPath.read(body, "$[?(@.currentlyActive == true)]");
        for (Map<String, Object> d : active) {
            mvc.perform(json(put("/api/discounts/{id}", ((Number) d.get("id")).longValue()), admin(),
                            "{\"percentage\":%s,\"description\":\"x\",\"startDate\":\"%s\",\"endDate\":\"%s\",\"active\":true}"
                                    .formatted(d.get("percentage"), d.get("startDate"), today)))
                    .andExpect(status().isOk());
        }
        mvc.perform(json(post("/api/products/{id}/discounts", productId), admin(),
                        "{\"percentage\":10,\"description\":\"Next week\",\"startDate\":\"%s\",\"endDate\":\"%s\"}"
                                .formatted(today.plusDays(1), today.plusDays(7))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentlyActive").value(false));
        // Today the 20% still applies; the 10% only counts between its dates.
        mvc.perform(get("/api/products/{id}", productId))
                .andExpect(jsonPath("$.discountPercentage").value(20.0));
        // An end date before the start date is rejected.
        mvc.perform(json(post("/api/products/{id}/discounts", productId), admin(),
                        "{\"percentage\":5,\"startDate\":\"%s\",\"endDate\":\"%s\"}".formatted(today.plusDays(5), today)))
                .andExpect(status().isBadRequest());
    }

    private void apply(long productId, int percentage) throws Exception {
        mvc.perform(json(post("/api/products/{id}/discounts", productId), admin(),
                        "{\"percentage\":%d,\"description\":\"Admin discount\",\"endDate\":null}".formatted(percentage)))
                .andExpect(status().isCreated());
    }

    private void switchOffActive(long productId) throws Exception {
        String body = read(get("/api/products/{id}/discounts", productId));
        List<Map<String, Object>> active = JsonPath.read(body, "$[?(@.currentlyActive == true)]");
        for (Map<String, Object> d : active) {
            String request = "{\"percentage\":%s,\"description\":\"%s\",\"startDate\":\"%s\",\"endDate\":%s,\"active\":false}"
                    .formatted(d.get("percentage"), d.get("description"), d.get("startDate"),
                            d.get("endDate") == null ? "null" : "\"" + d.get("endDate") + "\"");
            mvc.perform(json(put("/api/discounts/{id}", ((Number) d.get("id")).longValue()), admin(), request))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.currentlyActive").value(false));
        }
    }
}
