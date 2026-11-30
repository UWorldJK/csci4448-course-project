package ticketsystem.observers;

import ticketsystem.events.Event;
import ticketsystem.tickets.Ticket;

public interface IObserver {
    void update(Event event, Ticket ticket);
}
