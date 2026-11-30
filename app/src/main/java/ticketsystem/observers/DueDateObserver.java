package ticketsystem.observers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import ticketsystem.board.ColumnType;
import ticketsystem.events.Event;
import ticketsystem.tickets.Ticket;

import java.time.Duration;
import java.time.OffsetDateTime;

@Component
public class DueDateObserver implements IObserver {
    private static final Logger log = LoggerFactory.getLogger(DueDateObserver.class);
    static final Duration WARNING_WINDOW = Duration.ofHours(48);

    @Override
    public void update(Event event, Ticket ticket) {
        if (event != Event.CREATE && event != Event.UPDATE) {
            return;
        }
        if (isDueSoon(ticket, OffsetDateTime.now())) {
            log.warn("Ticket {} '{}' is due {}", ticket.getId(), ticket.getTitle(), ticket.getDueDate());
        }
    }

    // Due within the warning window (or overdue) and not finished yet.
    boolean isDueSoon(Ticket ticket, OffsetDateTime now) {
        if (ticket.getDueDate() == null || ticket.getStatus() == ColumnType.DONE
                || ticket.getStatus() == ColumnType.IN_PRODUCTION) {
            return false;
        }
        return ticket.getDueDate().isBefore(now.plus(WARNING_WINDOW));
    }
}
