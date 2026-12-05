# Ticket Management Project - CSCI4448

## Authors

Jacob Kurry and Chiranth

## Project Overview

A ticket management system in the style of Jira. It tracks stories, bug fixes and epics on Kanban boards and exposes everything through a REST API. It is built with Spring Boot, stores its data in PostgreSQL and runs in Docker.

**Stack:** Java 25, Gradle 9.7.1, Spring Boot 4.1.3 (Spring Framework 7, Hibernate 7, Jackson 3), PostgreSQL 17, Testcontainers, JUnit 6, Cucumber 8.1.0, JaCoCo.

## Running the project

Run the whole stack (Postgres and the app) in Docker:

```bash
docker compose up --build
curl localhost:8080/actuator/health    # {"status":"UP"}
```

Or run only the database in Docker and the app with Gradle:

```bash
docker compose up -d db
./gradlew bootRun
```

The app reads its database settings from `DB_URL`, `DB_USER` and `DB_PASSWORD`. The defaults in `app/src/main/resources/application.yaml` match `docker-compose.yml`. Those credentials are for local development only.

A Postman collection that walks through every endpoint is in `postman/TicketSystem.postman_collection.json`.

## Architecture

```
HTTP request
   │
   ▼
Controllers (TicketController, BoardController, DeveloperController)
   │  JSON <-> DTO records (api.dto)
   ▼
TicketManagementFacade (@Service, @Transactional)      ← Facade
   │        │                 │
   │        ▼                 ▼
   │   TicketFactory     TicketEventPublisher           ← Factory, Observer subject
   │                          │
   │                          ▼
   │                     IObserver beans (StatusChange, AssigneeChange, DueDate)
   ▼
Spring Data repositories (TicketRepository, BoardRepository, DeveloperRepository)
   │
   ▼
PostgreSQL
```

### Package layout

```
ticketsystem/
  TicketSystemApplication.java
  api/            ← TicketController, BoardController, DeveloperController, GlobalExceptionHandler
    dto/          ← request and response records
  board/          ← Board, IBoard, ColumnType
  developer/      ← Developer
  tickets/        ← Ticket, Story, BugFix, Epic, Priority
  factory/        ← TicketFactory
  facade/         ← TicketManagementFacade
  observers/      ← IObserver, IObservable, TicketEventPublisher, concrete observers
  events/         ← Event
  repository/     ← TicketRepository, BoardRepository, DeveloperRepository
  exceptions/     ← TicketNotFoundException, BoardNotFoundException, DeveloperNotFoundException, InvalidMoveException
```

### Key design decisions

1. **A ticket's status decides its column.** Each `Ticket` has a `ColumnType status`. A `Board` stores which columns it has and finds a column's tickets by filtering on status.
2. **The entities are the domain classes.** `Ticket`, `Board` and `Developer` carry their JPA annotations directly.
3. **Entities never go over HTTP.** Controllers take and return DTO records. The facade builds the DTOs inside its transaction, so lazy relations can still be read.
4. **The facade is the Observer subject**, through `TicketEventPublisher`. Entities are reloaded from the database on every request, so a list of observers stored on a `Ticket` would be lost.

## Domain classes

#### Ticket (abstract)

All ticket types share one `tickets` table. The `ticket_type` column says which subclass a row is.

```java
@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
public abstract class Ticket {
    Long id;
    String title;
    ColumnType status = ColumnType.BACKLOG;
    Board board;
    Epic epic;                 // parent epic, for stories and bug fixes
    String featureType;        // required
    String taskDescription;
    Developer assignedBy;
    Developer assignee;
    Priority priority;         // HIGHEST, HIGH, MEDIUM, LOW, LOWEST
    OffsetDateTime dueDate;
    Integer pointEstimate;

    void placeOnBoard(Board board, ColumnType column);
}
```

Two tickets are equal when they have the same database id. An unsaved ticket is only equal to itself.

#### Story, BugFix, Epic

```java
public class Story extends Ticket {
    String featureDetails;
}

public class BugFix extends Ticket {
    String bugDescription;
}

public class Epic extends Ticket {
    String epicGoals;
    String releaseName;
    List<Ticket> children;     // stories and bug fixes

    void addStory(Story story);
    void addBugFix(BugFix bugFix);
    void removeChild(Ticket child);
    void releaseChildren();    // unlinks every child, e.g. before the epic is deleted
    List<Story> getStories();
    List<BugFix> getBugFixes();
}
```

Adding a child to an epic sets both sides of the link. A child that already belongs to another epic is moved.

#### Board

```java
public class Board implements IBoard {
    Long id;
    String name;
    Set<ColumnType> columns;   // BACKLOG, TODO, READY, IN_PROGRESS, IN_REVIEW, DONE, IN_PRODUCTION
    List<Ticket> tickets;
    List<Developer> devs;

    void addTicket(Ticket ticket);                       // lands in the first column
    void addTicket(Ticket ticket, ColumnType column);
    void moveTicket(Long ticketId, ColumnType newColumn);
    void moveTicket(Ticket ticket, ColumnType newColumn);
    void removeTicket(Long ticketId);
    Ticket findTicket(Long ticketId);
    List<Ticket> getAllTickets();
    List<Ticket> getTicketsByColumn(ColumnType column);
    Set<ColumnType> getColumns();                        // in ColumnType order
    void addNewColumn(ColumnType column);
    void removeColumn(ColumnType column);                // refuses while the column has tickets
    void addDeveloper(Developer developer);
    boolean hasDeveloper(Developer developer);
}
```

Moving a ticket to a column the board doesn't have throws `InvalidMoveException`.

#### Developer

A `Developer` has an `id` and a `name`. A ticket can only be assigned to a developer who is on the ticket's board.

## Design patterns

#### 1. Facade: `TicketManagementFacade`

The facade is the single entry point for the REST API. Controllers call it and never touch the factory, the repositories or the observers directly. Every method returns DTOs.

```java
@Service
@Transactional
public class TicketManagementFacade {
    // Tickets
    TicketResponse createTicket(Long boardId, CreateTicketRequest request);
    TicketResponse getTicket(Long id);
    List<TicketResponse> listTickets();
    TicketResponse updateTicket(Long id, UpdateTicketRequest request);
    void deleteTicket(Long id);
    TicketResponse moveTicket(Long id, ColumnType target);
    TicketResponse assignTicket(Long id, Long developerId);

    // Boards
    BoardResponse createBoard(CreateBoardRequest request);
    BoardResponse getBoard(Long id);
    List<BoardResponse> listBoards();
    List<TicketSummary> getColumn(Long boardId, ColumnType column);
    BoardResponse addDeveloperToBoard(Long boardId, Long developerId);

    // Developers
    DeveloperResponse createDeveloper(String name);
    List<DeveloperResponse> listDevelopers();
}
```

#### 2. Factory: `TicketFactory`

`create(CreateTicketRequest, Developer)` builds the right `Ticket` subclass from a create request. It switches over the sealed `CreateTicketRequest` type, so adding a ticket type without a case in the factory is a compile error.

```java
public Ticket create(CreateTicketRequest request, Developer assignedBy);
public Ticket createStory(String featureDetails, String featureType, String taskDescription, Developer assignedBy, Priority priority);
public Ticket createBugFix(String bugDescription, String featureType, String taskDescription, Developer assignedBy, Priority priority);
public Ticket createEpic(String epicGoals, String releaseName, String featureType, String taskDescription, Developer assignedBy, Priority priority);
```

#### 3. Observer: `TicketEventPublisher` and `IObserver`

```java
public interface IObserver {
    void update(Event event, Ticket ticket);
}

public interface IObservable {
    void attach(IObserver observer);
    void remove(IObserver observer);
    void notifyObservers(Event event, Ticket ticket);
}
```

`TicketEventPublisher` is the subject. Spring passes every `IObserver` bean into its constructor, so a new observer only needs `@Component` to start receiving events. The facade publishes an `Event` (`CREATE`, `UPDATE`, `DELETE`, `REASSIGN`, `STATUS_CHANGE`) after each change.

Each observer ignores events it doesn't handle:

- **StatusChangeObserver** logs `STATUS_CHANGE` events.
- **AssigneeChangeObserver** logs `REASSIGN` events.
- **DueDateObserver** logs a warning on `CREATE` or `UPDATE` when an unfinished ticket is due within 48 hours or is overdue.

#### 4. Builder: `Board.Builder`

```java
Board board = Board.Builder.getNewBuilder("Sprint 1")
        .createNColumns(List.of(ColumnType.BACKLOG, ColumnType.IN_PROGRESS, ColumnType.DONE))
        .addTeamDevelopers(team)
        .addTickets(ticketsByColumn)
        .build();
```

`build()` rejects a blank name. `addTickets` rejects tickets for a column that wasn't created first.

## REST API

| Method | Path | Body | Success |
|---|---|---|---|
| `POST` | `/api/developers` | `{ "name": "..." }` | 201 |
| `GET` | `/api/developers` | – | 200 |
| `POST` | `/api/boards` | `{ "name": "...", "columns": [...], "developerIds": [...] }` | 201 |
| `GET` | `/api/boards` | – | 200 |
| `GET` | `/api/boards/{id}` | – | 200 |
| `GET` | `/api/boards/{id}/columns/{column}` | – | 200 |
| `POST` | `/api/boards/{id}/tickets` | create ticket | 201 |
| `POST` | `/api/boards/{id}/developers` | `{ "developerId": 1 }` | 200 |
| `GET` | `/api/tickets` | – | 200 |
| `GET` | `/api/tickets/{id}` | – | 200 |
| `PUT` | `/api/tickets/{id}` | update ticket | 200 |
| `DELETE` | `/api/tickets/{id}` | – | 204 |
| `PATCH` | `/api/tickets/{id}/status` | `{ "status": "IN_PROGRESS" }` | 200 |
| `PATCH` | `/api/tickets/{id}/assignee` | `{ "developerId": 1 }` | 200 |

`GET /actuator/health` and `GET /actuator/info` are also exposed.

### Creating a ticket

`POST /api/boards/{boardId}/tickets`. The `type` field (`STORY`, `BUG_FIX` or `EPIC`) picks the subclass.

```json
{
  "type": "STORY",
  "title": "User login",
  "description": "Email and password login",
  "featureType": "Feature",
  "priority": "HIGH",
  "assignedById": 1,
  "dueDate": "2026-12-31T00:00:00Z",
  "pointValue": 3,
  "epicId": 5,
  "featureDetails": "Email + password login"
}
```

- Every type needs `title`, `featureType`, `priority` and `assignedById`.
- `BUG_FIX` needs `bugDescription`. `EPIC` needs `epicGoals` and can take `releaseName`.
- `epicId` is only for stories and bug fixes. The epic must be on the same board.
- New tickets go into the board's first column.

`PUT /api/tickets/{id}` takes `title`, `description`, `priority`, `dueDate` and `pointValue`. Fields left out keep their current value.

### Responses

Ticket responses leave out null fields, such as `bugDescription` on a story or `assignee` when nobody is assigned. Epic responses list `storyIds` and `bugFixIds`.

A board response contains every column on the board, in `ColumnType` order, even when a column is empty:

```json
{
  "id": 3,
  "name": "Sprint 1",
  "columns": {
    "BACKLOG":     [ { "id": 42, "type": "STORY", "title": "User login", "priority": "HIGH" } ],
    "IN_PROGRESS": [],
    "DONE":        []
  },
  "developers": [ { "id": 1, "name": "Chiranth" } ]
}
```

### Errors

`GlobalExceptionHandler` turns exceptions into RFC 9457 `ProblemDetail` responses:

| Exception | Status |
|---|---|
| `TicketNotFoundException`, `BoardNotFoundException`, `DeveloperNotFoundException` | 404 |
| `InvalidMoveException` (missing column, developer not on the board) | 409 |
| `IllegalArgumentException` (bad epic link, blank board name) | 400 |
| Failed `@Valid` checks, unreadable JSON | 400 |

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Ticket 99 not found",
  "instance": "/api/tickets/99"
}
```

## Testing

```bash
./gradlew test     # runs every test and writes the JaCoCo report
./gradlew check    # also fails the build if method coverage is below 50%
```

- **Unit tests** cover `Ticket`, `Story`, `BugFix`, `Epic`, `Board`, `TicketFactory`, the observers and `TicketManagementFacade`. The facade tests mock the repositories, so they need no database.
- **Controller tests** use `@WebMvcTest` with a mocked facade (`BoardControllerTest`, `TicketControllerTest`).
- **Integration test:** `TicketSystemIntegrationTest` starts the whole app against a Postgres container from Testcontainers. It runs only when Docker is running and is skipped otherwise.
- **BDD:** the Cucumber scenarios in `app/src/test/resources/features/` run through `RunCucumberTest`. The step definitions are in `ticketsystem.stepdefs`.

Reports:

- Coverage: `app/build/reports/jacoco/test/html/index.html`
- Cucumber: `app/build/reports/cucumber.html`

Example scenario:

```gherkin
Scenario: Creating a BugFix ticket
  Given a kanban board with the following columns
    | BACKLOG |
    | TODO |
    | IN_PROGRESS |
    | DONE |
  And a BugFix ticket in the Backlog
  And a developer John is assigned to the BugFix ticket
  When John finishes the BugFix ticket
  Then Done column contains BugFix ticket
  And BugFix status is set to Done
```
