package ticketsystem;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Full stack: HTTP -> controllers -> facade -> JPA -> a real Postgres in Docker.
// Skipped (not failed) when Docker isn't running.
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = "tickets.backup-dir=build/test-backups")
class TicketSystemIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private JsonNode send(org.springframework.test.web.servlet.RequestBuilder request, int expectedStatus)
            throws Exception {
        String body = mvc.perform(request)
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
        return body.isEmpty() ? null : json.readTree(body);
    }

    private JsonNode postJson(String url, String body) throws Exception {
        return send(post(url).contentType(MediaType.APPLICATION_JSON).content(body), 201);
    }

    @Test
    void ticketLifecycleAcrossTheBoard() throws Exception {
        long dev = postJson("/api/developers", """
                {"name":"Chiranth"}""").get("id").asLong();

        long board = postJson("/api/boards", """
                {"name":"Sprint 1","columns":["DONE","BACKLOG","IN_PROGRESS"],"developerIds":[%d]}"""
                .formatted(dev)).get("id").asLong();

        long epic = postJson("/api/boards/" + board + "/tickets", """
                {"type":"EPIC","title":"Dashboard v2","featureType":"Epic","priority":"HIGH",
                 "assignedById":%d,"epicGoals":"Analytics","releaseName":"v2.0"}""".formatted(dev))
                .get("id").asLong();

        JsonNode story = postJson("/api/boards/" + board + "/tickets", """
                {"type":"STORY","title":"Login","featureType":"Feature","priority":"MEDIUM",
                 "assignedById":%d,"featureDetails":"Email login","epicId":%d}""".formatted(dev, epic));
        long storyId = story.get("id").asLong();
        assertEquals("BACKLOG", story.get("status").asString());
        assertEquals(epic, story.get("epicId").asLong());

        // Move, assign and read back
        JsonNode moved = send(patch("/api/tickets/" + storyId + "/status")
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"status":"IN_PROGRESS"}"""), 200);
        assertEquals("IN_PROGRESS", moved.get("status").asString());

        JsonNode assigned = send(patch("/api/tickets/" + storyId + "/assignee")
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"developerId":%d}""".formatted(dev)), 200);
        assertEquals("Chiranth", assigned.get("assignee").get("name").asString());

        // Board shows columns in lifecycle order with the story in IN_PROGRESS
        JsonNode boardJson = send(get("/api/boards/" + board), 200);
        assertEquals("[\"BACKLOG\",\"IN_PROGRESS\",\"DONE\"]",
                json.writeValueAsString(boardJson.get("columns").propertyNames()));
        assertEquals(storyId, boardJson.get("columns").get("IN_PROGRESS").get(0).get("id").asLong());

        JsonNode epicJson = send(get("/api/tickets/" + epic), 200);
        assertEquals(storyId, epicJson.get("storyIds").get(0).asLong());

        // Rules: missing column -> 409, missing ticket -> 404
        send(patch("/api/tickets/" + storyId + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"status":"IN_REVIEW"}"""), 409);
        send(get("/api/tickets/999999"), 404);

        // Export writes the JSON snapshot
        send(post("/api/boards/" + board + "/export"), 204);

        // Deleting the epic keeps its story but unlinks it
        send(delete("/api/tickets/" + epic), 204);
        JsonNode orphan = send(get("/api/tickets/" + storyId), 200);
        assertFalse(orphan.has("epicId"));
        send(get("/api/tickets/" + epic), 404);
    }
}
