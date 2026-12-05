package ticketsystem.observers;

import org.junit.jupiter.api.Test;
import ticketsystem.developer.Developer;
import ticketsystem.events.Event;
import ticketsystem.tickets.Priority;
import ticketsystem.tickets.Story;
import ticketsystem.tickets.Ticket;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

// These observers only log, so the tests check every branch runs without errors.
class LoggingObserversTest {
    private final Ticket ticket = new Story("details", "Feature", "desc", new Developer("Ada"), Priority.LOW);

    @Test
    void statusObserverHandlesMatchingAndOtherEvents() {
        StatusChangeObserver observer = new StatusChangeObserver();
        assertDoesNotThrow(() -> observer.update(Event.STATUS_CHANGE, ticket));
        assertDoesNotThrow(() -> observer.update(Event.CREATE, ticket));
    }

    @Test
    void assigneeObserverHandlesAssignedUnassignedAndOtherEvents() {
        AssigneeChangeObserver observer = new AssigneeChangeObserver();
        assertDoesNotThrow(() -> observer.update(Event.REASSIGN, ticket));
        ticket.setAssignee(new Developer("Bob"));
        assertDoesNotThrow(() -> observer.update(Event.REASSIGN, ticket));
        assertDoesNotThrow(() -> observer.update(Event.UPDATE, ticket));
    }
}
