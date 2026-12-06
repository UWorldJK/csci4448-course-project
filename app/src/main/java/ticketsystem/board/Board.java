package ticketsystem.board;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import ticketsystem.developer.Developer;
import ticketsystem.exceptions.InvalidMoveException;
import ticketsystem.exceptions.TicketNotFoundException;
import ticketsystem.tickets.Ticket;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Entity means that I want this class to be managed by the JPA and represented in the db.
// It does not yet say anything about how we are going to represent this
@Entity
public class Board implements IBoard {

  // the @Id annotation tells the JPA that this is going to be our primary key
  // the @GeneratedValue just says that this just should be created automatically
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY) // Identity means we create this ID when it is inserted into a new
                                                      // ROW
  private Long id;

  private String name;

  // Fields like name and whatever are automatically turned into columns,
  // however java collections like a Map, Set, List, ArrayList, e.t.c, need
  // special handling is required

  // We are not going to make this an entity because it does not needs its own ID
  // it is really just a table containing
  // the different types
  // So here we are going to create a separate table for our Columns
  // EAGER here means we load this with board
  @ElementCollection(fetch = FetchType.EAGER)
  // bc we created this here we know we automatically need a reference back to the
  // parent so we have FK in the board_columns table
  // This is going to name the table board columns
  @CollectionTable(name = "board_columns")
  // Store the column as readable words
  @Column(name = "column_type")
  // Store enums as numeric strings
  @Enumerated(EnumType.STRING)
  private Set<ColumnType> columns = new HashSet<>();

  // A ticket's status decides which column it is in; the board just holds the
  // tickets.
  // One board has many tickets
  // because it is mappedBy the board we know the board owns the relationship that
  // means the ticket will have a FK that references the board
  // Cascade means operations passed to board also pass to tickets
  // any ticket we remove from the list will also be deleted from tickets table
  // this means we never have to do tickets.delete(xyx) and we can just delegate
  // to the board
  // Lazy by default so tickets do not load until we actually touch this list.
  @OneToMany(mappedBy = "board", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<Ticket> tickets = new ArrayList<>();

  @ManyToMany
  private List<Developer> devs = new ArrayList<>();

  // Required by JPA
  protected Board() {
  }

  // We have this private constructor because we are going to have a BoardBuilder
  private Board(String name) {
    this.name = name;
  }

  // New tickets land in the board's first column.
  public void addTicket(Ticket ticket) {
    addTicket(ticket, firstColumn());
  }

  public void addTicket(Ticket ticket, ColumnType column) {
    requireColumn(column);
    ticket.placeOnBoard(this, column);
    if (!tickets.contains(ticket)) {
      tickets.add(ticket);
    }
  }

  public void moveTicket(Long ticketId, ColumnType newColumn) {
    moveTicket(findTicket(ticketId), newColumn);
  }

  public void moveTicket(Ticket ticket, ColumnType newColumn) {
    if (!tickets.contains(ticket)) {
      throw new InvalidMoveException("Ticket is not on board '" + name + "'");
    }
    requireColumn(newColumn);
    ticket.placeOnBoard(this, newColumn);
  }

  public void removeTicket(Long ticketId) {
    removeTicket(findTicket(ticketId));
  }

  public void removeTicket(Ticket ticket) {
    tickets.remove(ticket);
  }

  public Ticket findTicket(Long ticketId) {
    return tickets.stream()
        .filter(t -> ticketId.equals(t.getId()))
        .findFirst()
        .orElseThrow(() -> new TicketNotFoundException(ticketId));
  }

  public List<Ticket> getTicketsByColumn(ColumnType column) {
    return tickets.stream()
        .filter(ticket -> ticket.getStatus().equals(column))
        .toList();
  }

  public List<Ticket> getAllTickets() {
    return List.copyOf(tickets);
  }

  public void addNewColumn(ColumnType column) {
    columns.add(column);
  }

  // Refuses to drop a column that still has tickets, so no ticket is left without
  // a column.
  public void removeColumn(ColumnType column) {
    if (!getTicketsByColumn(column).isEmpty()) {
      throw new InvalidMoveException("Column " + column + " still has tickets; move them first");
    }
    columns.remove(column);
  }

  // Returned in ColumnType order, which is the order the board displays them.
  public Set<ColumnType> getColumns() {
    Set<ColumnType> ordered = EnumSet.noneOf(ColumnType.class);
    ordered.addAll(columns);
    return ordered;
  }

  public void addDeveloper(Developer developer) {
    if (!devs.contains(developer)) {
      devs.add(developer);
    }
  }

  public boolean hasDeveloper(Developer developer) {
    return devs.contains(developer);
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public List<Developer> getDevs() {
    return List.copyOf(devs);
  }

  private ColumnType firstColumn() {
    return getColumns().stream()
        .findFirst()
        .orElseThrow(() -> new InvalidMoveException("Board '" + name + "' has no columns"));
  }

  private void requireColumn(ColumnType column) {
    if (!columns.contains(column)) {
      throw new InvalidMoveException("Board '" + name + "' has no " + column + " column");
    }
  }

  public static class Builder {
    private final Board board;

    private Builder(String name) {
      this.board = new Board(name);
    }

    public static Builder getNewBuilder(String name) {
      return new Builder(name);
    }

    public Builder createNColumns(List<ColumnType> columnTypes) {
      board.columns.addAll(columnTypes);
      return this;
    }

    public Builder addTeamDevelopers(List<Developer> developers) {
      developers.forEach(board::addDeveloper);

      return this;
    }

    // Columns must be created first; tickets for a missing column are rejected.
    public Builder addTickets(Map<ColumnType, List<Ticket>> tickets) {
      for (Map.Entry<ColumnType, List<Ticket>> entry : tickets.entrySet()) {
        for (Ticket ticket : entry.getValue()) {
          board.addTicket(ticket, entry.getKey());
        }
      }
      return this;
    }

    public Board build() {
      if (board.name == null || board.name.isBlank()) {
        throw new IllegalArgumentException("Board name is required");
      }
      return board;
    }
  }
}
