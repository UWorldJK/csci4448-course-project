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
    // Fake IDs; the mocked facade decides what each one returns.
    private static final long BOARD_ID = 3;
    private static final long TICKET_ID = 7;
    private static final long MISSING_ID = 99;

    @Autowired
    MockMvc mvc;

    @MockitoBean
    TicketManagementFacade facade;

    @Test
    void createTicketPicksSubclassFromTypeField() throws Exception {
        when(facade.createTicket(eq(BOARD_ID), any(CreateBugFixRequest.class))).thenReturn(
                new TicketResponse(TICKET_ID, TicketType.BUG_FIX, "Crash", null, "Bug", ColumnType.BACKLOG, Priority.HIGHEST,
                        BOARD_ID, null, null, null, null, null, null, "Crashes on Safari", null, null, null, null));

        mvc.perform(post("/api/boards/{id}/tickets", BOARD_ID)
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
        mvc.perform(post("/api/boards/{id}/tickets", BOARD_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"SPIKE","title":"Research","featureType":"Spike","priority":"LOW","assignedById":1}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createTicketMissingRequiredFieldIsBadRequest() throws Exception {
        mvc.perform(post("/api/boards/{id}/tickets", BOARD_ID)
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
        when(facade.getBoard(MISSING_ID)).thenThrow(new BoardNotFoundException(MISSING_ID));

        mvc.perform(get("/api/boards/{id}", MISSING_ID))
                .andExpect(status().isNotFound());
    }
}
