package ticketsystem.board;

import ticketsystem.tickets.*;
import java.util.List;
import java.util.Set;

public interface IBoard {
  void moveTicket(Long ticketId, ColumnType newColumn);

  void moveTicket(Ticket ticket, ColumnType newColumn);

  void addTicket(Ticket ticket);

  void addTicket(Ticket ticket, ColumnType column);

  void removeTicket(Long ticketId);

  List<Ticket> getAllTickets();

  List<Ticket> getTicketsByColumn(ColumnType column);

  Set<ColumnType> getColumns();

  void addNewColumn(ColumnType column);

  void removeColumn(ColumnType column);
}
