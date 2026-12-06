package ticketsystem.tickets;

import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import ticketsystem.board.Board;
import ticketsystem.board.ColumnType;
import ticketsystem.developer.Developer;

import java.time.OffsetDateTime;

// All ticket types share one "tickets" table; ticket_type says which subclass a row is.
@Entity
@Table(name = "tickets")
// Even tho we have Bug, Epic, etc we can use one table for all of them so that
// is what we are telling JPA here
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
// The DiscriminatorColumn works with the Inheritance to say how can each row
// know what type of ticket is represents so this tells it that
@DiscriminatorColumn(name = "ticket_type")
public abstract class Ticket {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String title;

  // inital column type is always just to go to the backlog
  // same thing here
  @Enumerated(EnumType.STRING)
  private ColumnType status = ColumnType.BACKLOG;

  @ManyToOne
  private Board board;

  // Parent epic for stories and bug fixes; null for epics and standalone tickets.
  @ManyToOne
  private Epic epic;

  // Not final: JPA sets fields when loading rows. There are still no setters for
  // them.
  private String featureType;
  private String taskDescription;

  @ManyToOne
  private Developer assignedBy;

  // We need to tell JPA how to persist our Enum, in this case we store it as a
  // raw string
  @Enumerated(EnumType.STRING)
  private Priority priority;

  @ManyToOne
  private Developer assignee;
  private OffsetDateTime dueDate;
  private Integer pointEstimate;

  // Required by JPA
  protected Ticket() {
  }

  public Ticket(String featureType, String taskDescription, Developer assignedBy, Priority priority) {
    if (featureType == null || featureType.isEmpty()) {
      throw new IllegalArgumentException("Feature Type is Required");
    }
    this.featureType = featureType;
    this.taskDescription = taskDescription;
    this.assignedBy = assignedBy;
    this.priority = priority;
  }

  public Long getId() {
    return id;
  }

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getFeatureType() {
    return featureType;
  }

  public String getTaskDescription() {
    return taskDescription;
  }

  public void setTaskDescription(String taskDescription) {
    this.taskDescription = taskDescription;
  }

  public Developer getAssignedBy() {
    return assignedBy;
  }

  public Priority getPriority() {
    return priority;
  }

  public void setPriority(Priority priority) {
    this.priority = priority;
  }

  public Developer getAssignee() {
    return assignee;
  }

  public void setAssignee(Developer assignee) {
    this.assignee = assignee;
  }

  public ColumnType getStatus() {
    return status;
  }

  public Board getBoard() {
    return board;
  }

  public Epic getEpic() {
    return epic;
  }

  // Only Epic links children, so both sides of the relationship stay in sync.
  void setEpic(Epic epic) {
    this.epic = epic;
  }

  public OffsetDateTime getDueDate() {
    return dueDate;
  }

  public void setDueDate(OffsetDateTime dueDate) {
    this.dueDate = dueDate;
  }

  public Integer getPointValue() {
    return pointEstimate;
  }

  public void setPointValue(Integer pointEstimate) {
    this.pointEstimate = pointEstimate;
  }

  // Called by Board, which checks the column exists first. Use Board.moveTicket
  // instead.
  public void placeOnBoard(Board board, ColumnType column) {
    this.board = board;
    this.status = column;
  }

  // Tickets are the same if they are the same database row. Unsaved tickets are
  // only
  // equal to themselves.
  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof Ticket other)) {
      return false;
    }
    return id != null && id.equals(other.id);
  }

  @Override
  public int hashCode() {
    return getClass().hashCode();
  }
}
