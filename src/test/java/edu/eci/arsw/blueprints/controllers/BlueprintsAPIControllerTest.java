package edu.eci.arsw.blueprints.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.eci.arsw.blueprints.model.Blueprint;
import edu.eci.arsw.blueprints.model.Point;
import edu.eci.arsw.blueprints.persistence.BlueprintNotFoundException;
import edu.eci.arsw.blueprints.persistence.BlueprintPersistenceException;
import edu.eci.arsw.blueprints.services.BlueprintsServices;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BlueprintsAPIController.class)
class BlueprintsAPIControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BlueprintsServices services;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getAll_returns200AndWrappedResponse() throws Exception {
        Blueprint bp = new Blueprint("john", "house", List.of(new Point(1, 1)));
        when(services.getAllBlueprints()).thenReturn(Set.of(bp));

        mockMvc.perform(get("/api/v1/blueprints"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void byAuthor_notFound_returns404() throws Exception {
        when(services.getBlueprintsByAuthor("ghost"))
                .thenThrow(new BlueprintNotFoundException("author not found"));

        mockMvc.perform(get("/api/v1/blueprints/ghost"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("author not found"));
    }

    @Test
    void byAuthorAndName_found_returns200() throws Exception {
        Blueprint bp = new Blueprint("john", "house", List.of(new Point(1, 1)));
        when(services.getBlueprint("john", "house")).thenReturn(bp);

        mockMvc.perform(get("/api/v1/blueprints/john/house"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.author").value("john"))
                .andExpect(jsonPath("$.data.name").value("house"));
    }

    @Test
    void add_valid_returns201() throws Exception {
        var req = new BlueprintsAPIController.NewBlueprintRequest(
                "john", "kitchen", List.of(new Point(1, 1), new Point(2, 2)));

        mockMvc.perform(post("/api/v1/blueprints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201));

        verify(services).addNewBlueprint(any(Blueprint.class));
    }

    @Test
    void add_invalidBody_returns400() throws Exception {
        // author en blanco -> viola @NotBlank
        var req = new BlueprintsAPIController.NewBlueprintRequest("", "kitchen", List.of());

        mockMvc.perform(post("/api/v1/blueprints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void add_duplicateBlueprint_returns400() throws Exception {
        var req = new BlueprintsAPIController.NewBlueprintRequest(
                "john", "kitchen", List.of(new Point(1, 1)));

        doThrow(new BlueprintPersistenceException("blueprint already exists"))
                .when(services).addNewBlueprint(any(Blueprint.class));

        mockMvc.perform(post("/api/v1/blueprints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("blueprint already exists"));
    }

    @Test
    void addPoint_notFound_returns404() throws Exception {
        doThrow(new BlueprintNotFoundException("blueprint not found"))
                .when(services).addPoint(eq("john"), eq("ghost"), anyInt(), anyInt());

        mockMvc.perform(put("/api/v1/blueprints/john/ghost/points")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new Point(3, 3))))
                .andExpect(status().isNotFound());
    }

    @Test
    void addPoint_valid_returns202() throws Exception {
        mockMvc.perform(put("/api/v1/blueprints/john/kitchen/points")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new Point(3, 3))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.code").value(202));
    }
}