package ticketsystem.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import ticketsystem.tickets.Priority;
import ticketsystem.tickets.Ticket;

// Short form of a ticket for board columns.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TicketSummary(Long id, TicketType type, String title, Priority priority, DeveloperResponse assignee) {
    public static TicketSummary from(Ticket t) {
        return new TicketSummary(t.getId(), TicketType.of(t), t.getTitle(), t.getPriority(),
                DeveloperResponse.from(t.getAssignee()));
    }
}
