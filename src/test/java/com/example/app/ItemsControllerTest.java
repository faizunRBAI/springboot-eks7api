package com.example.app;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

/**
 * Contract tests for the Items CRUD API.
 *
 * <p>Runs against an in-memory H2 database (configured in
 * src/test/resources/application-test.yaml) so there is no Postgres dependency
 * in CI. The Flyway migration in the postgresql/ directory is NOT on the
 * test classpath — a H2-compatible schema is initialised by the test fixture
 * instead.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.MOCK,
    properties = {"spring.profiles.active=test"}
)
@AutoConfigureMockMvc
class ItemsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void reset() {
        jdbc.execute("DELETE FROM items");
    }

    @Test
    void listReturnsEmptyArrayWhenNoItemsExist() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/items"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$").isArray())
            .andExpect(MockMvcResultMatchers.jsonPath("$.length()").value(0));
    }

    @Test
    void createAndRetrieveAnItem() throws Exception {
        String created = mockMvc.perform(
            MockMvcRequestBuilders.post("/api/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"hello world\"}")
        )
            .andExpect(MockMvcResultMatchers.status().isCreated())
            .andExpect(MockMvcResultMatchers.jsonPath("$.id").isNumber())
            .andExpect(MockMvcResultMatchers.jsonPath("$.name").value("hello world"))
            .andReturn().getResponse().getContentAsString();

        // The list endpoint must return the item we just created.
        mockMvc.perform(MockMvcRequestBuilders.get("/api/items"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$[0].name").value("hello world"));
    }

    @Test
    void getOneReturns404ForUnknownId() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/items/999999"))
            .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    void createRejectsMissingName() throws Exception {
        mockMvc.perform(
            MockMvcRequestBuilders.post("/api/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")
        )
            .andExpect(MockMvcResultMatchers.status().isBadRequest());
    }

    @Test
    void createRejectsBlankName() throws Exception {
        mockMvc.perform(
            MockMvcRequestBuilders.post("/api/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"  \"}")
        )
            .andExpect(MockMvcResultMatchers.status().isBadRequest());
    }

    @Test
    void deleteRemovesAnItem() throws Exception {
        // Create an item first.
        String response = mockMvc.perform(
            MockMvcRequestBuilders.post("/api/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"to be deleted\"}")
        )
            .andExpect(MockMvcResultMatchers.status().isCreated())
            .andReturn().getResponse().getContentAsString();

        // Parse the id crudely — avoids pulling in a JSON library just for tests.
        long id = Long.parseLong(
            response.replaceAll(".*\"id\":(\\d+).*", "$1")
        );

        // Delete it.
        mockMvc.perform(MockMvcRequestBuilders.delete("/api/items/" + id))
            .andExpect(MockMvcResultMatchers.status().isNoContent());

        // Confirm it is gone.
        mockMvc.perform(MockMvcRequestBuilders.get("/api/items/" + id))
            .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    void deleteReturns404ForUnknownId() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.delete("/api/items/999999"))
            .andExpect(MockMvcResultMatchers.status().isNotFound());
    }
}
