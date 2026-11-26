package ticketsystem.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ticketsystem.api.dto.CreateBugFixRequest;
import ticketsystem.api.dto.TicketResponse;
import ticketsystem.api.dto.TicketType;
import ticketsystem.board.ColumnType;
import ticketsystem.exceptions.BoardNotFoundException;
import ticketsystem.facade.TicketManagementFacade;
import ticketsystem.tickets.Priority;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BoardController.class)
class BoardControllerTest {
    @Autowired
    MockMvc mvc;

    @MockitoBean
    TicketManagementFacade facade;

    @Test
    void createTicketPicksSubclassFromTypeField() throws Exception {
        when(facade.createTicket(eq(3L), any(CreateBugFixRequest.class))).thenReturn(
                new TicketResponse(7L, TicketType.BUG_FIX, "Crash", null, "Bug", ColumnType.BACKLOG, Priority.HIGHEST,
                        3L, null, null, null, null, null, null, "Crashes on Safari", null, null, null, null));

        mvc.perform(post("/api/boards/3/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"BUG_FIX","title":"Crash","featureType":"Bug","priority":"HIGHEST",
                                 "assignedById":1,"bugDescription":"Crashes on Safari"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("BUG_FIX"))
                .andExpect(jsonPath("$.bugDescription").value("Crashes on Safari"));
    }

    @Test
    void createTicketWithUnknownTypeIsBadRequest() throws Exception {
        mvc.perform(post("/api/boards/3/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"SPIKE","title":"Research","featureType":"Spike","priority":"LOW","assignedById":1}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createTicketMissingRequiredFieldIsBadRequest() throws Exception {
        mvc.perform(post("/api/boards/3/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"STORY","featureType":"Feature","priority":"LOW","assignedById":1}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createBoardRequiresColumns() throws Exception {
        mvc.perform(post("/api/boards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Sprint 1","columns":[]}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingBoardIs404() throws Exception {
        when(facade.getBoard(5L)).thenThrow(new BoardNotFoundException(5L));

        mvc.perform(get("/api/boards/5"))
                .andExpect(status().isNotFound());
    }
}
