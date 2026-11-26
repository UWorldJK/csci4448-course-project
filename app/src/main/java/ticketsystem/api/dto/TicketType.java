package ticketsystem.api.dto;

import ticketsystem.tickets.BugFix;
import ticketsystem.tickets.Epic;
import ticketsystem.tickets.Story;
import ticketsystem.tickets.Ticket;

public enum TicketType {
    STORY, BUG_FIX, EPIC;

    public static TicketType of(Ticket ticket) {
        return switch (ticket) {
            case Story s -> STORY;
            case BugFix b -> BUG_FIX;
            case Epic e -> EPIC;
            default -> throw new IllegalStateException("Unknown ticket type " + ticket.getClass());
        };
    }
}
