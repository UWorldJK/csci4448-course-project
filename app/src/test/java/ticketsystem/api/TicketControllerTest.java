package ticketsystem.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ticketsystem.api.dto.TicketResponse;
import ticketsystem.api.dto.TicketType;
import ticketsystem.board.ColumnType;
import ticketsystem.exceptions.InvalidMoveException;
import ticketsystem.exceptions.TicketNotFoundException;
import ticketsystem.facade.TicketManagementFacade;
import ticketsystem.tickets.Priority;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TicketController.class)
class TicketControllerTest {
    // Fake IDs; the mocked facade decides what each one returns.
    private static final long TICKET_ID = 1;
    private static final long BOARD_ID = 3;
    private static final long MISSING_ID = 99;

    @Autowired
    MockMvc mvc;

    @MockitoBean
    TicketManagementFacade facade;

    private static TicketResponse story(ColumnType status) {
        return new TicketResponse(TICKET_ID, TicketType.STORY, "Login", null, "Feature", status, Priority.HIGH, BOARD_ID,
                null, null, null, null, null, "Email login", null, null, null, null, null);
    }

    @Test
    void getReturnsTicketJson() throws Exception {
        when(facade.getTicket(TICKET_ID)).thenReturn(story(ColumnType.BACKLOG));

        mvc.perform(get("/api/tickets/{id}", TICKET_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(TICKET_ID))
                .andExpect(jsonPath("$.type").value("STORY"))
                .andExpect(jsonPath("$.status").value("BACKLOG"))
                .andExpect(jsonPath("$.bugDescription").doesNotExist());
    }

    @Test
    void getReturns404WhenMissing() throws Exception {
        when(facade.getTicket(MISSING_ID)).thenThrow(new TicketNotFoundException(MISSING_ID));

        mvc.perform(get("/api/tickets/{id}", MISSING_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Ticket " + MISSING_ID + " not found"));
    }

    @Test
    void moveReturnsUpdatedTicket() throws Exception {
        when(facade.moveTicket(TICKET_ID, ColumnType.IN_PROGRESS)).thenReturn(story(ColumnType.IN_PROGRESS));

        mvc.perform(patch("/api/tickets/{id}/status", TICKET_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"IN_PROGRESS"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void moveRejectsMissingStatus() throws Exception {
        mvc.perform(patch("/api/tickets/{id}/status", TICKET_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void moveToMissingColumnIsConflict() throws Exception {
        when(facade.moveTicket(TICKET_ID, ColumnType.IN_PRODUCTION))
                .thenThrow(new InvalidMoveException("Board 'Sprint' has no IN_PRODUCTION column"));

        mvc.perform(patch("/api/tickets/{id}/status", TICKET_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"IN_PRODUCTION"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete("/api/tickets/{id}", TICKET_ID))
                .andExpect(status().isNoContent());
    }
}
