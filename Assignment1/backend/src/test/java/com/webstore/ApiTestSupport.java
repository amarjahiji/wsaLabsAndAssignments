package com.webstore;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/** Starts the full application on in-memory H2 with the demo data; each test runs in a transaction that is rolled back. */
@SpringBootTest
@Transactional
public abstract class ApiTestSupport {

    @Autowired
    private WebApplicationContext context;

    protected MockMvc mvc;

    @BeforeEach
    void setUpMockMvc() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    protected String bearer(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.token");
    }

    protected String admin() throws Exception {
        return bearer("admin", "admin123");
    }

    protected String john() throws Exception {
        return bearer("john", "john123");
    }

    protected String emma() throws Exception {
        return bearer("emma", "emma123");
    }

    protected long productIdBySku(String sku) throws Exception {
        String body = mvc.perform(get("/api/products").param("q", sku))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.content[0].id")).longValue();
    }

    /** An order line for the first variant (size and color) of the product with this SKU. */
    protected String line(String sku, int quantity) throws Exception {
        String body = mvc.perform(get("/api/products").param("q", sku))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Number productId = JsonPath.read(body, "$.content[0].id");
        Number sizeId = JsonPath.read(body, "$.content[0].variants[0].size.id");
        Number colorId = JsonPath.read(body, "$.content[0].variants[0].color.id");
        return "{\"productId\":%d,\"sizeId\":%d,\"colorId\":%d,\"quantity\":%d}"
                .formatted(productId.longValue(), sizeId.longValue(), colorId.longValue(), quantity);
    }

    protected MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder builder, String token, String content) {
        MockHttpServletRequestBuilder result = builder.contentType(MediaType.APPLICATION_JSON).content(content);
        return token == null ? result : result.header("Authorization", token);
    }

    protected String read(MockHttpServletRequestBuilder builder) throws Exception {
        return mvc.perform(builder).andReturn().getResponse().getContentAsString();
    }
}
