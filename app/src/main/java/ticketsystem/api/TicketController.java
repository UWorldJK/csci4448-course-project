package ticketsystem.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ticketsystem.api.dto.DeveloperIdRequest;
import ticketsystem.api.dto.MoveTicketRequest;
import ticketsystem.api.dto.TicketResponse;
import ticketsystem.api.dto.UpdateTicketRequest;
import ticketsystem.facade.TicketManagementFacade;

import java.util.List;

// Tickets are created through their board: POST /api/boards/{id}/tickets (BoardController).
@RestController
@RequestMapping("/api/tickets")
public class TicketController {
    private final TicketManagementFacade facade;

    public TicketController(TicketManagementFacade facade) {
        this.facade = facade;
    }

    @GetMapping
    public List<TicketResponse> list() {
        return facade.listTickets();
    }

    @GetMapping("/{id}")
    public TicketResponse get(@PathVariable Long id) {
        return facade.getTicket(id);
    }

    @PutMapping("/{id}")
    public TicketResponse update(@PathVariable Long id, @Valid @RequestBody UpdateTicketRequest body) {
        return facade.updateTicket(id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        facade.deleteTicket(id);
    }

    @PatchMapping("/{id}/status")
    public TicketResponse move(@PathVariable Long id, @Valid @RequestBody MoveTicketRequest body) {
        return facade.moveTicket(id, body.status());
    }

    @PatchMapping("/{id}/assignee")
    public TicketResponse assign(@PathVariable Long id, @Valid @RequestBody DeveloperIdRequest body) {
        return facade.assignTicket(id, body.developerId());
    }
}
