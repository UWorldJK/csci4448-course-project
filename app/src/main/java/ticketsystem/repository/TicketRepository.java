package ticketsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ticketsystem.board.ColumnType;
import ticketsystem.tickets.Ticket;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByBoardIdAndStatus(Long boardId, ColumnType status);
    List<Ticket> findByAssigneeId(Long developerId);
}
