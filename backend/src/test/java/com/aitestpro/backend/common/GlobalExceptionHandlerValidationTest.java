package com.aitestpro.backend.common;

import com.aitestpro.backend.controller.ProjectController;
import com.aitestpro.backend.dto.project.CreateProjectRequest;
import com.aitestpro.backend.repository.AuthSessionRepository;
import com.aitestpro.backend.service.ProjectService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProjectController.class)
@AutoConfigureMockMvc(addFilters = false)
class GlobalExceptionHandlerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProjectService projectService;

    @MockBean
    private AuthSessionRepository authSessionRepository;

    @Test
    void createProjectReturnsFieldSpecificValidationDetails() throws Exception {
        CreateProjectRequest request = new CreateProjectRequest();
        request.setName("qutar");
        request.setDescription("");
        request.setWebsiteUrl("https://example.com/" + "z".repeat(2100));
        request.setCreatedByUserId(1L);

        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details", hasItem(containsString("websiteUrl"))));
    }

    @Test
    void createProjectAcceptsValidQatarAirwaysUrlPayloadShape() throws Exception {
        // This only asserts the request passes controller validation (service is mocked).
        Map<String, Object> body = Map.of(
                "name", "qutar",
                "description", "",
                "websiteUrl", "https://www.qatarairways.com/",
                "createdByUserId", 1
        );

        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());
    }
}
