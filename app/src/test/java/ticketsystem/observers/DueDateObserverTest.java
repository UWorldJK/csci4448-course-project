package ticketsystem.observers;

import org.junit.jupiter.api.Test;
import ticketsystem.board.Board;
import ticketsystem.board.ColumnType;
import ticketsystem.developer.Developer;
import ticketsystem.tickets.BugFix;
import ticketsystem.tickets.Priority;
import ticketsystem.tickets.Ticket;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DueDateObserverTest {
    private final DueDateObserver observer = new DueDateObserver();
    private final OffsetDateTime now = OffsetDateTime.parse("2026-11-26T12:00:00Z");
    private final Ticket ticket = new BugFix("Crash", "Bug", "Fix crash", new Developer("Dev"), Priority.HIGH);

    @Test
    void noDueDateIsNeverDueSoon() {
        assertFalse(observer.isDueSoon(ticket, now));
    }

    @Test
    void dueWithinTwoDaysIsDueSoon() {
        ticket.setDueDate(now.plusHours(47));
        assertTrue(observer.isDueSoon(ticket, now));
    }

    @Test
    void overdueIsDueSoon() {
        ticket.setDueDate(now.minusDays(1));
        assertTrue(observer.isDueSoon(ticket, now));
    }

    @Test
    void dueNextWeekIsNotDueSoon() {
        ticket.setDueDate(now.plusDays(7));
        assertFalse(observer.isDueSoon(ticket, now));
    }

    @Test
    void finishedTicketIsNotDueSoon() {
        Board board = Board.Builder.getNewBuilder("Board")
                .createNColumns(List.of(ColumnType.BACKLOG, ColumnType.DONE))
                .build();
        board.addTicket(ticket);
        board.moveTicket(ticket, ColumnType.DONE);
        ticket.setDueDate(now.minusDays(1));

        assertFalse(observer.isDueSoon(ticket, now));
    }
}
