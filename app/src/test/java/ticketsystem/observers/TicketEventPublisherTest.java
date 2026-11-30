package ticketsystem.observers;

import org.junit.jupiter.api.Test;
import ticketsystem.developer.Developer;
import ticketsystem.events.Event;
import ticketsystem.tickets.Priority;
import ticketsystem.tickets.Story;
import ticketsystem.tickets.Ticket;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TicketEventPublisherTest {
    private final Ticket ticket = new Story("Details", "Feature", "Task", new Developer("Dev"), Priority.LOW);

    // Records every notification it receives.
    static class RecordingObserver implements IObserver {
        final List<Event> events = new ArrayList<>();

        @Override
        public void update(Event event, Ticket ticket) {
            events.add(event);
        }
    }

    @Test
    void notifiesEveryAttachedObserver() {
        RecordingObserver first = new RecordingObserver();
        RecordingObserver second = new RecordingObserver();
        TicketEventPublisher publisher = new TicketEventPublisher(List.of(first, second));

        publisher.notifyObservers(Event.STATUS_CHANGE, ticket);

        assertEquals(List.of(Event.STATUS_CHANGE), first.events);
        assertEquals(List.of(Event.STATUS_CHANGE), second.events);
    }

    @Test
    void removedObserverStopsReceivingEvents() {
        RecordingObserver observer = new RecordingObserver();
        TicketEventPublisher publisher = new TicketEventPublisher(List.of(observer));

        publisher.remove(observer);
        publisher.notifyObservers(Event.CREATE, ticket);

        assertTrue(observer.events.isEmpty());
    }
}
