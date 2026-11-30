package ticketsystem.observers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import ticketsystem.events.Event;
import ticketsystem.tickets.Ticket;

@Component
public class AssigneeChangeObserver implements IObserver {
    private static final Logger log = LoggerFactory.getLogger(AssigneeChangeObserver.class);

    @Override
    public void update(Event event, Ticket ticket) {
        if (event != Event.REASSIGN || ticket.getAssignee() == null) {
            return;
        }
        log.info("Ticket {} '{}' assigned to {}", ticket.getId(), ticket.getTitle(), ticket.getAssignee().getName());
    }
}
