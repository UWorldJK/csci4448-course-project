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
    @Autowired
    MockMvc mvc;

    @MockitoBean
    TicketManagementFacade facade;

    private static TicketResponse story(ColumnType status) {
        return new TicketResponse(1L, TicketType.STORY, "Login", null, "Feature", status, Priority.HIGH, 3L,
                null, null, null, null, null, "Email login", null, null, null, null, null);
    }

    @Test
    void getReturnsTicketJson() throws Exception {
        when(facade.getTicket(1L)).thenReturn(story(ColumnType.BACKLOG));

        mvc.perform(get("/api/tickets/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.type").value("STORY"))
                .andExpect(jsonPath("$.status").value("BACKLOG"))
                .andExpect(jsonPath("$.bugDescription").doesNotExist());
    }

    @Test
    void getReturns404WhenMissing() throws Exception {
        when(facade.getTicket(99L)).thenThrow(new TicketNotFoundException(99L));

        mvc.perform(get("/api/tickets/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Ticket 99 not found"));
    }

    @Test
    void moveReturnsUpdatedTicket() throws Exception {
        when(facade.moveTicket(1L, ColumnType.IN_PROGRESS)).thenReturn(story(ColumnType.IN_PROGRESS));

        mvc.perform(patch("/api/tickets/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"IN_PROGRESS"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void moveRejectsMissingStatus() throws Exception {
        mvc.perform(patch("/api/tickets/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void moveToMissingColumnIsConflict() throws Exception {
        when(facade.moveTicket(1L, ColumnType.IN_PRODUCTION))
                .thenThrow(new InvalidMoveException("Board 'Sprint' has no IN_PRODUCTION column"));

        mvc.perform(patch("/api/tickets/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"IN_PRODUCTION"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete("/api/tickets/1"))
                .andExpect(status().isNoContent());
    }
}
