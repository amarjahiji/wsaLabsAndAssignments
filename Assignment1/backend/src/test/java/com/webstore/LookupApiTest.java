package com.webstore;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

/** The CRUD endpoints of genders, categories, brands, sizes and colors. */
class LookupApiTest extends ApiTestSupport {

    @Test
    void listsArePublicAndSorted() throws Exception {
        mvc.perform(get("/api/genders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Children"));
        mvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Dresses"))
                .andExpect(jsonPath("$[0].description").value("Day and evening dresses"));
        mvc.perform(get("/api/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Adidas"));
        // Sizes follow sort_order, not the alphabet.
        mvc.perform(get("/api/sizes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("XS"))
                .andExpect(jsonPath("$[0].sortOrder").value(1))
                .andExpect(jsonPath("$[5].name").value("XXL"));
        mvc.perform(get("/api/colors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Beige"))
                .andExpect(jsonPath("$[0].hexCode").value("#D7CCC8"));
    }

    @Test
    void genderLifecycle() throws Exception {
        long id = create("/api/genders", "{\"name\":\"Teens\"}", "teens");
        mvc.perform(get("/api/genders/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Teens"));
        mvc.perform(json(put("/api/genders/{id}", id), simple(), "{\"name\":\"Teenagers\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("teenagers"));
        deleteAndCheckGone("/api/genders/{id}", id);
    }

    @Test
    void categoryLifecycle() throws Exception {
        long id = create("/api/categories", "{\"name\":\"Hats\",\"description\":\"Caps and beanies\"}", "hats");
        mvc.perform(json(put("/api/categories/{id}", id), simple(), "{\"name\":\"Hats & Caps\",\"description\":\"Headwear\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("hats_caps"))
                .andExpect(jsonPath("$.description").value("Headwear"));
        deleteAndCheckGone("/api/categories/{id}", id);
    }

    @Test
    void brandLifecycle() throws Exception {
        long id = create("/api/brands", "{\"name\":\"New Balance\",\"description\":\"Sports shoes\"}", "new_balance");
        mvc.perform(json(put("/api/brands/{id}", id), simple(), "{\"name\":\"New Balance\",\"description\":\"Running gear\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Running gear"));
        deleteAndCheckGone("/api/brands/{id}", id);
    }

    @Test
    void sizeLifecycle() throws Exception {
        long id = create("/api/sizes", "{\"name\":\"XXXL\",\"sortOrder\":7}", "xxxl");
        mvc.perform(get("/api/sizes"))
                .andExpect(jsonPath("$[6].name").value("XXXL"));
        mvc.perform(json(put("/api/sizes/{id}", id), simple(), "{\"name\":\"3XL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("3xl"))
                .andExpect(jsonPath("$.sortOrder").value(0));
        deleteAndCheckGone("/api/sizes/{id}", id);
    }

    @Test
    void colorLifecycle() throws Exception {
        long id = create("/api/colors", "{\"name\":\"Teal\",\"hexCode\":\"#008080\"}", "teal");
        mvc.perform(json(put("/api/colors/{id}", id), simple(), "{\"name\":\"Dark Teal\",\"hexCode\":\"#005F5F\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("dark_teal"))
                .andExpect(jsonPath("$.hexCode").value("#005F5F"));
        mvc.perform(json(post("/api/colors"), simple(), "{\"name\":\"Purple\",\"hexCode\":\"purple\"}"))
                .andExpect(status().isBadRequest());
        deleteAndCheckGone("/api/colors/{id}", id);
    }

    @Test
    void namesThatGiveAnExistingSlugAreRejected() throws Exception {
        mvc.perform(json(post("/api/brands"), simple(), "{\"name\":\"tommy-hilfiger\"}"))
                .andExpect(status().isConflict());
        mvc.perform(json(post("/api/sizes"), simple(), "{\"name\":\"xl\"}"))
                .andExpect(status().isConflict());
        long id = create("/api/colors", "{\"name\":\"Teal\"}", "teal");
        mvc.perform(json(put("/api/colors/{id}", id), simple(), "{\"name\":\"Black\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void valuesUsedByProductsCannotBeDeleted() throws Exception {
        String product = read(get("/api/products").param("page_size", "1"));
        String[][] lookups = {{"gender", "genders"}, {"category", "categories"}, {"brand", "brands"},
                {"size", "sizes"}, {"color", "colors"}};
        for (String[] lookup : lookups) {
            long id = ((Number) JsonPath.read(product, "$.content[0]." + lookup[0] + ".id")).longValue();
            mvc.perform(delete("/api/" + lookup[1] + "/{id}", id).header("Authorization", admin()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message", containsString("is used by")));
        }
    }

    @Test
    void rolesAndMissingIds() throws Exception {
        mvc.perform(json(post("/api/genders"), null, "{\"name\":\"Teens\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(json(post("/api/genders"), john(), "{\"name\":\"Teens\"}"))
                .andExpect(status().isForbidden());
        long id = create("/api/genders", "{\"name\":\"Teens\"}", "teens");
        mvc.perform(delete("/api/genders/{id}", id).header("Authorization", simple()))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/genders/{id}", id).header("Authorization", advanced()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/brands/999"))
                .andExpect(status().isNotFound());
        mvc.perform(json(put("/api/sizes/999"), simple(), "{\"name\":\"XXXL\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void extraFieldsFromTheCatalogPageAreIgnored() throws Exception {
        // The admin catalog form can send a leftover field from another type, e.g. a description for a color.
        create("/api/colors", "{\"name\":\"Teal\",\"hexCode\":\"#008080\",\"description\":\"left over\"}", "teal");
    }

    private long create(String url, String body, String expectedSlug) throws Exception {
        String response = mvc.perform(json(post(url), simple(), body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value(expectedSlug))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private void deleteAndCheckGone(String url, long id) throws Exception {
        mvc.perform(delete(url, id).header("Authorization", admin()))
                .andExpect(status().isNoContent());
        mvc.perform(get(url, id))
                .andExpect(status().isNotFound());
    }
}
