package ticketsystem.observers;

import org.springframework.stereotype.Component;
import ticketsystem.events.Event;
import ticketsystem.tickets.Ticket;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// The Observer subject. Spring passes in every IObserver bean, so a new observer only
// needs @Component to start receiving events.
@Component
public class TicketEventPublisher implements IObservable {
    private final List<IObserver> observers = new CopyOnWriteArrayList<>();

    public TicketEventPublisher(List<IObserver> observers) {
        observers.forEach(this::attach);
    }

    @Override
    public void attach(IObserver observer) {
        observers.add(observer);
    }

    @Override
    public void remove(IObserver observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(Event event, Ticket ticket) {
        observers.forEach(observer -> observer.update(event, ticket));
    }
}
