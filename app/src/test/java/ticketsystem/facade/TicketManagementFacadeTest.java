package ticketsystem.facade;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import ticketsystem.api.dto.BoardResponse;
import ticketsystem.api.dto.CreateBoardRequest;
import ticketsystem.api.dto.CreateBugFixRequest;
import ticketsystem.api.dto.CreateEpicRequest;
import ticketsystem.api.dto.CreateStoryRequest;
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
import ticketsystem.observers.TicketEventPublisher;
import ticketsystem.repository.BoardRepository;
import ticketsystem.repository.DeveloperRepository;
import ticketsystem.repository.TicketRepository;
import ticketsystem.tickets.BugFix;
import ticketsystem.tickets.Epic;
import ticketsystem.tickets.Priority;
import ticketsystem.tickets.Story;
import ticketsystem.tickets.Ticket;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Unit tests for the facade with mocked repositories, so they run without a database.
class TicketManagementFacadeTest {
    // Fake database IDs. Nothing is saved anywhere; the mocked repositories just hand these back.
    private static final long DEV_ID = 1;          // Ada, on the board's team
    private static final long OTHER_DEV_ID = 2;    // Bob, not on the team
    private static final long NEW_DEV_ID = 4;      // ID "assigned" when a developer is saved
    private static final long BOARD_ID = 10;
    private static final long OTHER_BOARD_ID = 11;
    private static final long EPIC_ID = 5;
    private static final long STORY_ID = 7;
    private static final long MISSING_ID = 99;     // no board/ticket/developer has this ID

    private TicketRepository tickets;
    private BoardRepository boards;
    private DeveloperRepository developers;
    private TicketEventPublisher events;
    private TicketManagementFacade facade;

    private Developer dev;
    private Board board;

    @BeforeEach
    void setUp() {
        tickets = mock(TicketRepository.class);
        boards = mock(BoardRepository.class);
        developers = mock(DeveloperRepository.class);
        events = mock(TicketEventPublisher.class);
        facade = new TicketManagementFacade(tickets, boards, developers, new TicketFactory(), events);

        dev = withId(new Developer("Ada"), DEV_ID);
        board = Board.Builder.getNewBuilder("Sprint")
                .createNColumns(List.of(ColumnType.BACKLOG, ColumnType.IN_PROGRESS, ColumnType.DONE))
                .addTeamDevelopers(List.of(dev))
                .build();
        withId(board, BOARD_ID);

        when(developers.findById(DEV_ID)).thenReturn(Optional.of(dev));
        when(boards.findById(BOARD_ID)).thenReturn(Optional.of(board));
        when(tickets.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));
        when(boards.save(any(Board.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static <T> T withId(T entity, Long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }

    private Story storyOnBoard(Long id) {
        Story story = withId(new Story("details", "Feature", "desc", dev, Priority.MEDIUM), id);
        board.addTicket(story);
        when(tickets.findById(id)).thenReturn(Optional.of(story));
        return story;
    }

    private Epic epicOnBoard(Long id) {
        Epic epic = withId(new Epic("goals", "v1", "Feature", "desc", dev, Priority.HIGH), id);
        board.addTicket(epic);
        when(tickets.findById(id)).thenReturn(Optional.of(epic));
        return epic;
    }

    @Test
    void createTicketPlacesItInFirstColumnAndNotifies() {
        CreateStoryRequest request = new CreateStoryRequest("Login", "desc", "Feature", Priority.HIGH,
                DEV_ID, null, 3, null, "details");

        TicketResponse response = facade.createTicket(BOARD_ID, request);

        assertEquals("Login", response.title());
        assertEquals(ColumnType.BACKLOG, response.status());
        assertEquals(BOARD_ID, response.boardId());
        verify(tickets).save(any(Story.class));
        verify(events).notifyObservers(eq(Event.CREATE), any(Story.class));
    }

    @Test
    void createStoryLinksToEpic() {
        Epic epic = epicOnBoard(EPIC_ID);
        CreateStoryRequest request = new CreateStoryRequest("Child", null, "Feature", Priority.LOW,
                DEV_ID, null, null, EPIC_ID, null);

        facade.createTicket(BOARD_ID, request);

        assertEquals(1, epic.getStories().size());
    }

    @Test
    void createBugFixLinksToEpic() {
        Epic epic = epicOnBoard(EPIC_ID);
        CreateBugFixRequest request = new CreateBugFixRequest("Crash", null, "Bug", Priority.HIGH,
                DEV_ID, null, null, EPIC_ID, "NPE on login");

        facade.createTicket(BOARD_ID, request);

        assertEquals(1, epic.getBugFixes().size());
    }

    @Test
    void createTicketRejectsNonEpicParent() {
        storyOnBoard(STORY_ID);
        CreateStoryRequest request = new CreateStoryRequest("Child", null, "Feature", Priority.LOW,
                DEV_ID, null, null, STORY_ID, null);

        assertThrows(IllegalArgumentException.class, () -> facade.createTicket(BOARD_ID, request));
    }

    @Test
    void createTicketRejectsEpicOnOtherBoard() {
        Board other = withId(Board.Builder.getNewBuilder("Other")
                .createNColumns(List.of(ColumnType.BACKLOG)).build(), OTHER_BOARD_ID);
        Epic epic = withId(new Epic("goals", "v1", "Feature", "desc", dev, Priority.HIGH), EPIC_ID);
        other.addTicket(epic);
        when(tickets.findById(EPIC_ID)).thenReturn(Optional.of(epic));
        CreateStoryRequest request = new CreateStoryRequest("Child", null, "Feature", Priority.LOW,
                DEV_ID, null, null, EPIC_ID, null);

        assertThrows(IllegalArgumentException.class, () -> facade.createTicket(BOARD_ID, request));
    }

    @Test
    void createEpicIgnoresEpicLinking() {
        CreateEpicRequest request = new CreateEpicRequest("Epic", null, "Feature", Priority.HIGH,
                DEV_ID, null, null, "goals", "v1");

        TicketResponse response = facade.createTicket(BOARD_ID, request);

        assertEquals("goals", response.epicGoals());
    }

    @Test
    void createTicketOnMissingBoardThrows() {
        when(boards.findById(MISSING_ID)).thenReturn(Optional.empty());
        CreateStoryRequest request = new CreateStoryRequest("X", null, "Feature", Priority.LOW,
                DEV_ID, null, null, null, null);

        assertThrows(BoardNotFoundException.class, () -> facade.createTicket(MISSING_ID, request));
    }

    @Test
    void getTicketReturnsDtoOrThrows() {
        storyOnBoard(STORY_ID);
        when(tickets.findById(MISSING_ID)).thenReturn(Optional.empty());

        assertEquals(STORY_ID, facade.getTicket(STORY_ID).id());
        assertThrows(TicketNotFoundException.class, () -> facade.getTicket(MISSING_ID));
    }

    @Test
    void listTicketsMapsAll() {
        Story story = storyOnBoard(STORY_ID);
        when(tickets.findAll()).thenReturn(List.of(story));

        assertEquals(1, facade.listTickets().size());
    }

    @Test
    void updateTicketChangesOnlyGivenFields() {
        Story story = storyOnBoard(STORY_ID);
        story.setTitle("Old");
        OffsetDateTime due = OffsetDateTime.parse("2026-12-31T00:00:00Z");

        TicketResponse response = facade.updateTicket(STORY_ID,
                new UpdateTicketRequest("New", "new desc", Priority.LOW, due, 5));

        assertEquals("New", response.title());
        assertEquals("new desc", response.description());
        assertEquals(Priority.LOW, response.priority());
        assertEquals(due, response.dueDate());
        assertEquals(5, response.pointValue());
        verify(events).notifyObservers(Event.UPDATE, story);
    }

    @Test
    void updateTicketWithEmptyRequestKeepsValues() {
        Story story = storyOnBoard(STORY_ID);
        story.setTitle("Keep");

        TicketResponse response = facade.updateTicket(STORY_ID, new UpdateTicketRequest(null, null, null, null, null));

        assertEquals("Keep", response.title());
        assertEquals(Priority.MEDIUM, response.priority());
    }

    @Test
    void deleteTicketUnlinksFromEpicAndRemovesFromBoard() {
        Epic epic = epicOnBoard(EPIC_ID);
        Story story = storyOnBoard(STORY_ID);
        epic.addStory(story);

        facade.deleteTicket(STORY_ID);

        assertTrue(epic.getStories().isEmpty());
        assertFalse(board.getAllTickets().contains(story));
        verify(events).notifyObservers(Event.DELETE, story);
    }

    @Test
    void deleteEpicReleasesChildren() {
        Epic epic = epicOnBoard(EPIC_ID);
        Story story = storyOnBoard(STORY_ID);
        epic.addStory(story);

        facade.deleteTicket(EPIC_ID);

        assertNull(story.getEpic());
        assertTrue(board.getAllTickets().contains(story));
    }

    @Test
    void moveTicketChangesColumn() {
        storyOnBoard(STORY_ID);

        TicketResponse response = facade.moveTicket(STORY_ID, ColumnType.IN_PROGRESS);

        assertEquals(ColumnType.IN_PROGRESS, response.status());
        verify(events).notifyObservers(eq(Event.STATUS_CHANGE), any(Story.class));
    }

    @Test
    void assignTicketToBoardMember() {
        storyOnBoard(STORY_ID);

        TicketResponse response = facade.assignTicket(STORY_ID, DEV_ID);

        assertEquals(DEV_ID, response.assignee().id());
        verify(events).notifyObservers(eq(Event.REASSIGN), any(Story.class));
    }

    @Test
    void assignTicketRejectsDeveloperNotOnBoard() {
        storyOnBoard(STORY_ID);
        Developer outsider = withId(new Developer("Bob"), OTHER_DEV_ID);
        when(developers.findById(OTHER_DEV_ID)).thenReturn(Optional.of(outsider));

        assertThrows(InvalidMoveException.class, () -> facade.assignTicket(STORY_ID, OTHER_DEV_ID));
    }

    @Test
    void assignTicketToMissingDeveloperThrows() {
        storyOnBoard(STORY_ID);
        when(developers.findById(MISSING_ID)).thenReturn(Optional.empty());

        assertThrows(DeveloperNotFoundException.class, () -> facade.assignTicket(STORY_ID, MISSING_ID));
    }

    @Test
    void createBoardWithAndWithoutTeam() {
        BoardResponse withTeam = facade.createBoard(
                new CreateBoardRequest("Team", List.of(ColumnType.TODO, ColumnType.DONE), List.of(DEV_ID)));
        BoardResponse noTeam = facade.createBoard(
                new CreateBoardRequest("Solo", List.of(ColumnType.TODO), null));

        assertEquals(1, withTeam.developers().size());
        assertEquals(List.of(ColumnType.TODO, ColumnType.DONE), List.copyOf(withTeam.columns().keySet()));
        assertTrue(noTeam.developers().isEmpty());
    }

    @Test
    void getAndListBoards() {
        when(boards.findAll()).thenReturn(List.of(board));

        assertEquals("Sprint", facade.getBoard(BOARD_ID).name());
        assertEquals(1, facade.listBoards().size());
    }

    @Test
    void getColumnReturnsTicketsOrRejectsMissingColumn() {
        storyOnBoard(STORY_ID);

        List<TicketSummary> backlog = facade.getColumn(BOARD_ID, ColumnType.BACKLOG);

        assertEquals(1, backlog.size());
        assertThrows(InvalidMoveException.class, () -> facade.getColumn(BOARD_ID, ColumnType.IN_REVIEW));
    }

    @Test
    void addDeveloperToBoard() {
        Developer bob = withId(new Developer("Bob"), OTHER_DEV_ID);
        when(developers.findById(OTHER_DEV_ID)).thenReturn(Optional.of(bob));

        BoardResponse response = facade.addDeveloperToBoard(BOARD_ID, OTHER_DEV_ID);

        assertEquals(2, response.developers().size());
    }

    @Test
    void createAndListDevelopers() {
        when(developers.save(any(Developer.class))).thenAnswer(inv -> withId(inv.getArgument(0), NEW_DEV_ID));
        when(developers.findAll()).thenReturn(List.of(dev));

        DeveloperResponse created = facade.createDeveloper("Grace");
        List<DeveloperResponse> all = facade.listDevelopers();

        assertEquals("Grace", created.name());
        assertEquals(1, all.size());
    }
}
