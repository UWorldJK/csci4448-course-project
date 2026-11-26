package ticketsystem.board;

import ticketsystem.tickets.*;
import java.util.List;

public interface IBoard {
  void moveTicket(Long ticketId, ColumnType newColumn);

  void addTicket(Ticket ticket);

  void removeTicket(Long ticketId);

  List<Ticket> getAllTickets();

  List<Ticket> getTicketsByColumn(ColumnType column);

  void addNewColumn(ColumnType column);

  void removeColumn(ColumnType column);
}
