package ticketsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ticketsystem.board.ColumnType;
import ticketsystem.tickets.Ticket;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
  List<Ticket> findByBoardIdAndStatus(Long boardId, ColumnType status);

  // These methods allow us to avoid writing pure SQL and we dont provide
  // implementations instead we use the standard naming convention
  // and Spring + JPA are able to parse out and provide an implementation in the
  // IoC container
  // findBy<Property><Condition><Operator><Property>...
  List<Ticket> findByAssigneeId(Long developerId);
}
