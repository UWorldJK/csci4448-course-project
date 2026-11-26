package ticketsystem.observers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import ticketsystem.events.Event;
import ticketsystem.tickets.Ticket;

@Component
public class StatusChangeObserver implements IObserver {
    private static final Logger log = LoggerFactory.getLogger(StatusChangeObserver.class);

    @Override
    public void update(Event event, Ticket ticket) {
        if (event != Event.STATUS_CHANGE) {
            return;
        }
        log.info("Ticket {} '{}' moved to {}", ticket.getId(), ticket.getTitle(), ticket.getStatus());
    }
}
