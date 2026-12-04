package com.webstore;

import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class ReportApiTest extends ApiTestSupport {

    @Test
    void dailyEarningsCoverTheLast30Days() throws Exception {
        mvc.perform(get("/api/reports/earnings").param("period", "daily").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(30))
                .andExpect(jsonPath("$.totalOrders").value(8))
                .andExpect(jsonPath("$.totalRevenue", greaterThan(0.0)));
    }

    @Test
    void monthlyEarningsCoverTwelveMonths() throws Exception {
        mvc.perform(get("/api/reports/earnings").param("period", "monthly").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(12))
                .andExpect(jsonPath("$.totalOrders").value(15));
    }

    @Test
    void topProductsAreOrderedByUnitsSold() throws Exception {
        mvc.perform(get("/api/reports/top-products").param("limit", "3").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products.length()").value(3))
                .andExpect(jsonPath("$.products[0].sku").value("ADI-TS-C-BLU-S"))
                .andExpect(jsonPath("$.products[0].unitsSold").value(6));
    }

    @Test
    void generatedReportsAreStoredInHistory() throws Exception {
        mvc.perform(get("/api/reports/top-products").header("Authorization", admin()));
        mvc.perform(get("/api/reports/history").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("TOP_PRODUCTS"))
                .andExpect(jsonPath("$[0].generatedBy").value("admin"));
    }

    @Test
    void invalidPeriodIsRejected() throws Exception {
        mvc.perform(get("/api/reports/earnings").param("period", "yearly").header("Authorization", admin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void summaryListsLowStockProducts() throws Exception {
        mvc.perform(get("/api/reports/summary").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordersByStatus.PENDING").value(2))
                .andExpect(jsonPath("$.lowStockProducts[0].sku").value("ADI-TS-C-BLU-S"))
                .andExpect(jsonPath("$.lowStockProducts[0].size").value("S"))
                .andExpect(jsonPath("$.lowStockProducts[0].color").value("Blue"));
    }
}
