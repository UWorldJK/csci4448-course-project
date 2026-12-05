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

        dev = withId(new Developer("Ada"), 1L);
        board = Board.Builder.getNewBuilder("Sprint")
                .createNColumns(List.of(ColumnType.BACKLOG, ColumnType.IN_PROGRESS, ColumnType.DONE))
                .addTeamDevelopers(List.of(dev))
                .build();
        withId(board, 10L);

        when(developers.findById(1L)).thenReturn(Optional.of(dev));
        when(boards.findById(10L)).thenReturn(Optional.of(board));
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
                1L, null, 3, null, "details");

        TicketResponse response = facade.createTicket(10L, request);

        assertEquals("Login", response.title());
        assertEquals(ColumnType.BACKLOG, response.status());
        assertEquals(10L, response.boardId());
        verify(tickets).save(any(Story.class));
        verify(events).notifyObservers(eq(Event.CREATE), any(Story.class));
    }

    @Test
    void createStoryLinksToEpic() {
        Epic epic = epicOnBoard(5L);
        CreateStoryRequest request = new CreateStoryRequest("Child", null, "Feature", Priority.LOW,
                1L, null, null, 5L, null);

        facade.createTicket(10L, request);

        assertEquals(1, epic.getStories().size());
    }

    @Test
    void createBugFixLinksToEpic() {
        Epic epic = epicOnBoard(5L);
        CreateBugFixRequest request = new CreateBugFixRequest("Crash", null, "Bug", Priority.HIGH,
                1L, null, null, 5L, "NPE on login");

        facade.createTicket(10L, request);

        assertEquals(1, epic.getBugFixes().size());
    }

    @Test
    void createTicketRejectsNonEpicParent() {
        storyOnBoard(6L);
        CreateStoryRequest request = new CreateStoryRequest("Child", null, "Feature", Priority.LOW,
                1L, null, null, 6L, null);

        assertThrows(IllegalArgumentException.class, () -> facade.createTicket(10L, request));
    }

    @Test
    void createTicketRejectsEpicOnOtherBoard() {
        Board other = withId(Board.Builder.getNewBuilder("Other")
                .createNColumns(List.of(ColumnType.BACKLOG)).build(), 11L);
        Epic epic = withId(new Epic("goals", "v1", "Feature", "desc", dev, Priority.HIGH), 5L);
        other.addTicket(epic);
        when(tickets.findById(5L)).thenReturn(Optional.of(epic));
        CreateStoryRequest request = new CreateStoryRequest("Child", null, "Feature", Priority.LOW,
                1L, null, null, 5L, null);

        assertThrows(IllegalArgumentException.class, () -> facade.createTicket(10L, request));
    }

    @Test
    void createEpicIgnoresEpicLinking() {
        CreateEpicRequest request = new CreateEpicRequest("Epic", null, "Feature", Priority.HIGH,
                1L, null, null, "goals", "v1");

        TicketResponse response = facade.createTicket(10L, request);

        assertEquals("goals", response.epicGoals());
    }

    @Test
    void createTicketOnMissingBoardThrows() {
        when(boards.findById(99L)).thenReturn(Optional.empty());
        CreateStoryRequest request = new CreateStoryRequest("X", null, "Feature", Priority.LOW,
                1L, null, null, null, null);

        assertThrows(BoardNotFoundException.class, () -> facade.createTicket(99L, request));
    }

    @Test
    void getTicketReturnsDtoOrThrows() {
        storyOnBoard(7L);
        when(tickets.findById(8L)).thenReturn(Optional.empty());

        assertEquals(7L, facade.getTicket(7L).id());
        assertThrows(TicketNotFoundException.class, () -> facade.getTicket(8L));
    }

    @Test
    void listTicketsMapsAll() {
        Story story = storyOnBoard(7L);
        when(tickets.findAll()).thenReturn(List.of(story));

        assertEquals(1, facade.listTickets().size());
    }

    @Test
    void updateTicketChangesOnlyGivenFields() {
        Story story = storyOnBoard(7L);
        story.setTitle("Old");
        OffsetDateTime due = OffsetDateTime.parse("2026-12-31T00:00:00Z");

        TicketResponse response = facade.updateTicket(7L,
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
        Story story = storyOnBoard(7L);
        story.setTitle("Keep");

        TicketResponse response = facade.updateTicket(7L, new UpdateTicketRequest(null, null, null, null, null));

        assertEquals("Keep", response.title());
        assertEquals(Priority.MEDIUM, response.priority());
    }

    @Test
    void deleteTicketUnlinksFromEpicAndRemovesFromBoard() {
        Epic epic = epicOnBoard(5L);
        Story story = storyOnBoard(7L);
        epic.addStory(story);

        facade.deleteTicket(7L);

        assertTrue(epic.getStories().isEmpty());
        assertFalse(board.getAllTickets().contains(story));
        verify(events).notifyObservers(Event.DELETE, story);
    }

    @Test
    void deleteEpicReleasesChildren() {
        Epic epic = epicOnBoard(5L);
        Story story = storyOnBoard(7L);
        epic.addStory(story);

        facade.deleteTicket(5L);

        assertNull(story.getEpic());
        assertTrue(board.getAllTickets().contains(story));
    }

    @Test
    void moveTicketChangesColumn() {
        storyOnBoard(7L);

        TicketResponse response = facade.moveTicket(7L, ColumnType.IN_PROGRESS);

        assertEquals(ColumnType.IN_PROGRESS, response.status());
        verify(events).notifyObservers(eq(Event.STATUS_CHANGE), any(Story.class));
    }

    @Test
    void assignTicketToBoardMember() {
        storyOnBoard(7L);

        TicketResponse response = facade.assignTicket(7L, 1L);

        assertEquals(1L, response.assignee().id());
        verify(events).notifyObservers(eq(Event.REASSIGN), any(Story.class));
    }

    @Test
    void assignTicketRejectsDeveloperNotOnBoard() {
        storyOnBoard(7L);
        Developer outsider = withId(new Developer("Bob"), 2L);
        when(developers.findById(2L)).thenReturn(Optional.of(outsider));

        assertThrows(InvalidMoveException.class, () -> facade.assignTicket(7L, 2L));
    }

    @Test
    void assignTicketToMissingDeveloperThrows() {
        storyOnBoard(7L);
        when(developers.findById(3L)).thenReturn(Optional.empty());

        assertThrows(DeveloperNotFoundException.class, () -> facade.assignTicket(7L, 3L));
    }

    @Test
    void createBoardWithAndWithoutTeam() {
        BoardResponse withTeam = facade.createBoard(
                new CreateBoardRequest("Team", List.of(ColumnType.TODO, ColumnType.DONE), List.of(1L)));
        BoardResponse noTeam = facade.createBoard(
                new CreateBoardRequest("Solo", List.of(ColumnType.TODO), null));

        assertEquals(1, withTeam.developers().size());
        assertEquals(List.of(ColumnType.TODO, ColumnType.DONE), List.copyOf(withTeam.columns().keySet()));
        assertTrue(noTeam.developers().isEmpty());
    }

    @Test
    void getAndListBoards() {
        when(boards.findAll()).thenReturn(List.of(board));

        assertEquals("Sprint", facade.getBoard(10L).name());
        assertEquals(1, facade.listBoards().size());
    }

    @Test
    void getColumnReturnsTicketsOrRejectsMissingColumn() {
        storyOnBoard(7L);

        List<TicketSummary> backlog = facade.getColumn(10L, ColumnType.BACKLOG);

        assertEquals(1, backlog.size());
        assertThrows(InvalidMoveException.class, () -> facade.getColumn(10L, ColumnType.IN_REVIEW));
    }

    @Test
    void addDeveloperToBoard() {
        Developer bob = withId(new Developer("Bob"), 2L);
        when(developers.findById(2L)).thenReturn(Optional.of(bob));

        BoardResponse response = facade.addDeveloperToBoard(10L, 2L);

        assertEquals(2, response.developers().size());
    }

    @Test
    void createAndListDevelopers() {
        when(developers.save(any(Developer.class))).thenAnswer(inv -> withId(inv.getArgument(0), 4L));
        when(developers.findAll()).thenReturn(List.of(dev));

        DeveloperResponse created = facade.createDeveloper("Grace");
        List<DeveloperResponse> all = facade.listDevelopers();

        assertEquals("Grace", created.name());
        assertEquals(1, all.size());
    }
}
