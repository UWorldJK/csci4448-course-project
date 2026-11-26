package ticketsystem.board;

import ticketsystem.developer.Developer;
import ticketsystem.factory.TicketFactory;
import ticketsystem.tickets.Ticket;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Board implements IBoard {

  private final Set<ColumnType> columns = EnumSet.noneOf(ColumnType.class);
  private final List<Ticket> tickets = new ArrayList<>();
  private final List<Developer> devs;
  private final String name;

  private Board(String name) {
    this.name = name;
    this.devs = new ArrayList<>();
  }

  public List<Ticket> getTicketsByColumn(ColumnType column) {
    return tickets.stream()
        .filter(ticket -> ticket.getStatus().equals(column))
        .toList();
  }

  public void removeTicket(Ticket ticket) {
    tickets.remove(ticket);
  }

  public void addTicket(Ticket ticket) {
    tickets.add(ticket);
  }

  public List<Ticket> getAllTickets() {
    return tickets;
  }

  public void addNewColumn(ColumnType column) {
    columns.add(column);
  }

  public void removeColumn(ColumnType column) {
    columns.remove(column);
  }

  public void moveTicket() {
  }

  public void getTicketsByColumn() {
  }

  public void addNewColumn() {
  }

  public void removeColumnHard() {
  }

  public void removeColumnSoft() {
  }

  public EnumMap<ColumnType, Column> getColumns() {
    return columns;
  }

  public String getName() {
    return name;
  }

  public List<Developer> getDevs() {
    return devs;
  }

  public static class Builder {
    private final Board board;
    private final TicketFactory ticketFactory;

    private Builder(String name, TicketFactory ticketFactory) {
      this.board = new Board(name);
      this.ticketFactory = ticketFactory;
    }

    public static Builder getNewBuilder(String name, TicketFactory ticketFactory) {
      return new Builder(name, ticketFactory);
    }

    public Builder createNColumns(List<ColumnType> columnTypes) {
      for (ColumnType type : columnTypes) {
        board.columns.put(type, new Column());
      }
      return this;
    }

    public Builder addTeamDevelopers(List<Developer> developers) {
      board.devs.addAll(developers);

      return this;
    }

    public Builder addTickets(Map<ColumnType, List<Ticket>> tickets) {
      for (Map.Entry<ColumnType, List<Ticket>> entry : tickets.entrySet()) {
        ColumnType columnType = entry.getKey();
        List<Ticket> ticketList = entry.getValue();

        Column column = board.columns.get(columnType);
        if (column != null) {
          column.tickets.addAll(ticketList);
        }
      }
      return this;
    }

    public Board build() {
      return board;
    }
  }
}
