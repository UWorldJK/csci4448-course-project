package ticketsystem.facade;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ticketsystem.api.dto.BoardResponse;
import ticketsystem.api.dto.CreateBoardRequest;
import ticketsystem.api.dto.CreateBugFixRequest;
import ticketsystem.api.dto.CreateStoryRequest;
import ticketsystem.api.dto.CreateTicketRequest;
import ticketsystem.api.dto.DeveloperResponse;
import ticketsystem.api.dto.TicketResponse;
import ticketsystem.api.dto.TicketSummary;
import ticketsystem.api.dto.UpdateTicketRequest;
import ticketsystem.board.Board;
import ticketsystem.board.ColumnType;
import ticketsystem.developer.Developer;
import ticketsystem.events.Event;
import ticketsystem.exceptions.BoardNotFoundException;
import ticketsystem.exceptions.DeveloperNotFoundException;
import ticketsystem.exceptions.InvalidMoveException;
import ticketsystem.exceptions.TicketNotFoundException;
import ticketsystem.factory.TicketFactory;
import ticketsystem.files.FileStorageManager;
import ticketsystem.observers.TicketEventPublisher;
import ticketsystem.repository.BoardRepository;
import ticketsystem.repository.DeveloperRepository;
import ticketsystem.repository.TicketRepository;
import ticketsystem.tickets.BugFix;
import ticketsystem.tickets.Epic;
import ticketsystem.tickets.Story;
import ticketsystem.tickets.Ticket;

import java.io.File;
import java.util.List;

// One entry point for everything the REST API does. Controllers call this class and
// never touch the factory, repositories, observers or file storage directly.
//
// Methods return DTOs, not entities: they are built inside the transaction, so lazy
// relations (an epic's children, for example) can still be read.
@Service
@Transactional
public class TicketManagementFacade {
    private final TicketRepository tickets;
    private final BoardRepository boards;
    private final DeveloperRepository developers;
    private final TicketFactory factory;
    private final TicketEventPublisher events;
    private final FileStorageManager storage;

    public TicketManagementFacade(TicketRepository tickets, BoardRepository boards, DeveloperRepository developers,
                                  TicketFactory factory, TicketEventPublisher events, FileStorageManager storage) {
        this.tickets = tickets;
        this.boards = boards;
        this.developers = developers;
        this.factory = factory;
        this.events = events;
        this.storage = storage;
    }

    // ---- Tickets ----

    public TicketResponse createTicket(Long boardId, CreateTicketRequest request) {
        Board board = findBoard(boardId);
        Developer assignedBy = findDeveloper(request.assignedById());

        Ticket ticket = factory.create(request, assignedBy);
        board.addTicket(ticket);
        linkToEpic(ticket, request, board);
        tickets.save(ticket);

        events.notifyObservers(Event.CREATE, ticket);
        return TicketResponse.from(ticket);
    }

    @Transactional(readOnly = true)
    public TicketResponse getTicket(Long id) {
        return TicketResponse.from(findTicket(id));
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> listTickets() {
        return tickets.findAll().stream().map(TicketResponse::from).toList();
    }

    public TicketResponse updateTicket(Long id, UpdateTicketRequest request) {
        Ticket ticket = findTicket(id);
        if (request.title() != null) {
            ticket.setTitle(request.title());
        }
        if (request.description() != null) {
            ticket.setTaskDescription(request.description());
        }
        if (request.priority() != null) {
            ticket.setPriority(request.priority());
        }
        if (request.dueDate() != null) {
            ticket.setDueDate(request.dueDate());
        }
        if (request.pointValue() != null) {
            ticket.setPointValue(request.pointValue());
        }
        events.notifyObservers(Event.UPDATE, ticket);
        return TicketResponse.from(ticket);
    }

    public void deleteTicket(Long id) {
        Ticket ticket = findTicket(id);
        if (ticket.getEpic() != null) {
            ticket.getEpic().removeChild(ticket);
        }
        if (ticket instanceof Epic epic) {
            epic.releaseChildren();
        }
        events.notifyObservers(Event.DELETE, ticket);
        // orphanRemoval on Board.tickets deletes the row
        ticket.getBoard().removeTicket(ticket);
    }

    public TicketResponse moveTicket(Long id, ColumnType target) {
        Ticket ticket = findTicket(id);
        ticket.getBoard().moveTicket(ticket, target);
        events.notifyObservers(Event.STATUS_CHANGE, ticket);
        return TicketResponse.from(ticket);
    }

    public TicketResponse assignTicket(Long id, Long developerId) {
        Ticket ticket = findTicket(id);
        Developer developer = findDeveloper(developerId);
        if (!ticket.getBoard().hasDeveloper(developer)) {
            throw new InvalidMoveException(
                    "Developer " + developerId + " is not on board '" + ticket.getBoard().getName() + "'");
        }
        ticket.setAssignee(developer);
        events.notifyObservers(Event.REASSIGN, ticket);
        return TicketResponse.from(ticket);
    }

    // ---- Boards ----

    public BoardResponse createBoard(CreateBoardRequest request) {
        List<Developer> team = request.developerIds() == null
                ? List.of()
                : request.developerIds().stream().map(this::findDeveloper).toList();

        Board board = Board.Builder.getNewBuilder(request.name())
                .createNColumns(request.columns())
                .addTeamDevelopers(team)
                .build();
        return BoardResponse.from(boards.save(board));
    }

    @Transactional(readOnly = true)
    public BoardResponse getBoard(Long id) {
        return BoardResponse.from(findBoard(id));
    }

    @Transactional(readOnly = true)
    public List<BoardResponse> listBoards() {
        return boards.findAll().stream().map(BoardResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<TicketSummary> getColumn(Long boardId, ColumnType column) {
        Board board = findBoard(boardId);
        if (!board.getColumns().contains(column)) {
            throw new InvalidMoveException("Board '" + board.getName() + "' has no " + column + " column");
        }
        return board.getTicketsByColumn(column).stream().map(TicketSummary::from).toList();
    }

    public BoardResponse addDeveloperToBoard(Long boardId, Long developerId) {
        Board board = findBoard(boardId);
        board.addDeveloper(findDeveloper(developerId));
        return BoardResponse.from(board);
    }

    @Transactional(readOnly = true)
    public File exportBoard(Long boardId) {
        return storage.saveBoard(BoardResponse.from(findBoard(boardId)));
    }

    // ---- Developers ----

    public DeveloperResponse createDeveloper(String name) {
        return DeveloperResponse.from(developers.save(new Developer(name)));
    }

    @Transactional(readOnly = true)
    public List<DeveloperResponse> listDevelopers() {
        return developers.findAll().stream().map(DeveloperResponse::from).toList();
    }

    // ---- Helpers ----

    private void linkToEpic(Ticket ticket, CreateTicketRequest request, Board board) {
        Long epicId = switch (request) {
            case CreateStoryRequest r -> r.epicId();
            case CreateBugFixRequest r -> r.epicId();
            default -> null;
        };
        if (epicId == null) {
            return;
        }
        if (!(findTicket(epicId) instanceof Epic epic)) {
            throw new IllegalArgumentException("Ticket " + epicId + " is not an epic");
        }
        if (!board.equals(epic.getBoard())) {
            throw new IllegalArgumentException("Epic " + epicId + " is on a different board");
        }
        switch (ticket) {
            case Story story -> epic.addStory(story);
            case BugFix bugFix -> epic.addBugFix(bugFix);
            default -> throw new IllegalArgumentException("Only stories and bug fixes can belong to an epic");
        }
    }

    private Ticket findTicket(Long id) {
        return tickets.findById(id).orElseThrow(() -> new TicketNotFoundException(id));
    }

    private Board findBoard(Long id) {
        return boards.findById(id).orElseThrow(() -> new BoardNotFoundException(id));
    }

    private Developer findDeveloper(Long id) {
        return developers.findById(id).orElseThrow(() -> new DeveloperNotFoundException(id));
    }
}
