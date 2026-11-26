package ticketsystem.observers;

import ticketsystem.events.Event;
import ticketsystem.tickets.Ticket;

public interface IObservable {
    void attach(IObserver observer);
    void remove(IObserver observer);

    void notifyObservers(Event event, Ticket ticket);
}
