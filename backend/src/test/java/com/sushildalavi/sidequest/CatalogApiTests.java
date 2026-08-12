package com.sushildalavi.sidequest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.hamcrest.Matchers;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
class CatalogApiTests {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void catalogSavedAndPlanFlowWorks() throws Exception {
        mockMvc.perform(get("/api/v1/places"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Docklands Museum"));

        mockMvc.perform(get("/api/v1/places"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(Matchers.greaterThanOrEqualTo(40)));

        mockMvc.perform(put("/api/v1/saved/{placeId}", "11111111-1111-1111-1111-111111111111")
                        .header("X-Profile-Key", "demo"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/saved").header("X-Profile-Key", "demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].place.name").value("Mission Brew Lab"));

        mockMvc.perform(post("/api/v1/plans")
                        .header("X-Profile-Key", "demo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Coffee and cliffs",
                                  "notes": "A gentle loop",
                                  "placeIds": [
                                    "11111111-1111-1111-1111-111111111111",
                                    "77777777-7777-7777-7777-777777777777"
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stops[0].id").isNotEmpty())
                .andExpect(jsonPath("$.stops[1].id").isNotEmpty());

        mockMvc.perform(get("/api/v1/plans").header("X-Profile-Key", "demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Coffee and cliffs"));

        mockMvc.perform(delete("/api/v1/saved/{placeId}", "11111111-1111-1111-1111-111111111111")
                        .header("X-Profile-Key", "demo"))
                .andExpect(status().isNoContent());
    }

    @Test
    void unknownPlacesReturn404() throws Exception {
        mockMvc.perform(get("/api/v1/places/{placeId}", "00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound());
    }

    @Test
    void radiusAndViewportQueriesWorkInFallbackMode() throws Exception {
        mockMvc.perform(get("/api/v1/places")
                        .param("q", "brew")
                        .param("latitude", "37.7612")
                        .param("longitude", "-122.4219")
                        .param("radiusKm", "1.5")
                        .param("limit", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Mission Brew Lab"));

        mockMvc.perform(get("/api/v1/places")
                        .param("northLatitude", "37.8000")
                        .param("southLatitude", "37.7500")
                        .param("eastLongitude", "-122.3900")
                        .param("westLongitude", "-122.4400")
                        .param("limit", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Docklands Museum"));
    }
}
