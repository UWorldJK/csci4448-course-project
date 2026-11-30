package ticketsystem.stepdefs;

import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.junit.jupiter.api.Assertions;
import ticketsystem.board.Board;
import ticketsystem.board.ColumnType;
import ticketsystem.tickets.BugFix;
import ticketsystem.tickets.Epic;
import ticketsystem.tickets.Story;
import ticketsystem.tickets.Ticket;
import ticketsystem.developer.Developer;
import ticketsystem.tickets.Priority;

import java.util.ArrayList;
import java.util.List;

public class TicketStepDefs {
    private Board board;
    private Ticket currentTicket;
    private Developer currentDeveloper;
    private List<Ticket> storyTickets;

    @Given("a kanban board with the following columns")
    public void createBoardWithColumns(io.cucumber.datatable.DataTable dataTable) {
        List<String> columns = dataTable.asList();
        List<ColumnType> columnTypes = new ArrayList<>();

        for (String columnName : columns) {
            try {
                ColumnType type = ColumnType.valueOf(columnName.trim());
                columnTypes.add(type);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid column type: " + columnName, e);
            }
        }

        this.board = Board.Builder.getNewBuilder("Test Board")
                .createNColumns(columnTypes)
                .build();

        Assertions.assertNotNull(board, "Board should be created");
    }

    @And("a BugFix ticket in the Backlog")
    public void createBugFixTicket() {
        Developer assignedBy = new Developer("SystemUser");
        currentTicket = new BugFix(
                "Database connection timeout",
                "Bug",
                "Fix login issue",
                assignedBy,
                Priority.HIGH
        );
        board.addTicket(currentTicket);

        Assertions.assertEquals(ColumnType.BACKLOG, currentTicket.getStatus(), "BugFix should start in the Backlog");
    }

    @And("a developer {word} is assigned to the BugFix ticket")
    public void assignDeveloperToBugFix(String developerName) {
        currentDeveloper = new Developer(developerName);
        currentTicket.setAssignee(currentDeveloper);

        Assertions.assertEquals(currentDeveloper, currentTicket.getAssignee(),
                "Developer should be assigned to ticket");
    }

    @When("John finishes the BugFix ticket")
    public void completeBugFixTicket() {
        board.moveTicket(currentTicket, ColumnType.DONE);
    }

    @Then("Done column contains BugFix ticket")
    public void verifyTicketInDoneColumn() {
        Assertions.assertTrue(board.getTicketsByColumn(ColumnType.DONE).contains(currentTicket),
                "Done column should contain the BugFix");
        Assertions.assertTrue(board.getTicketsByColumn(ColumnType.BACKLOG).isEmpty(), "Backlog should be empty");
    }

    @And("BugFix status is set to Done")
    public void verifyBugFixStatusIsDone() {
        Assertions.assertEquals(ColumnType.DONE, currentTicket.getStatus());
    }

    @And("a Story ticket in the Backlog with details {string}")
    public void createStoryTicket(String featureDetails) {
        Developer assignedBy = new Developer("SystemUser");
        currentTicket = new Story(
                featureDetails,
                "Story",
                "Implement user authentication",
                assignedBy,
                Priority.MEDIUM
        );
        board.addTicket(currentTicket);

        Assertions.assertEquals(ColumnType.BACKLOG, currentTicket.getStatus(), "Story should start in the Backlog");
    }

    @And("a developer {word} is assigned to the Story ticket")
    public void assignDeveloperToStory(String developerName) {
        currentDeveloper = new Developer(developerName);
        currentTicket.setAssignee(currentDeveloper);

        Assertions.assertEquals(currentDeveloper, currentTicket.getAssignee(),
                "Developer should be assigned to story");
    }

    @When("Alice moves the Story to In Progress")
    public void moveStoryToInProgress() {
        board.moveTicket(currentTicket, ColumnType.IN_PROGRESS);
        Assertions.assertEquals(ColumnType.IN_PROGRESS, currentTicket.getStatus());
    }

    @And("Alice completes the Story and moves it to Done")
    public void completeStory() {
        board.moveTicket(currentTicket, ColumnType.DONE);
    }

    @Then("Done column contains Story ticket")
    public void verifyStoryInDoneColumn() {
        Assertions.assertTrue(board.getTicketsByColumn(ColumnType.DONE).contains(currentTicket),
                "Done column should contain the Story");
    }

    @And("Story status is set to Done")
    public void verifyStoryStatusIsDone() {
        Assertions.assertEquals(ColumnType.DONE, currentTicket.getStatus());
    }

    @And("an Epic ticket {string} with goal {string}")
    public void createEpicTicket(String releaseName, String epicGoal) {
        Developer assignedBy = new Developer("SystemUser");
        currentTicket = new Epic(
                epicGoal,
                releaseName,
                "Epic",
                "Release planning",
                assignedBy,
                Priority.HIGH
        );
        board.addTicket(currentTicket);

        Assertions.assertEquals(releaseName, ((Epic) currentTicket).getReleaseName());
    }

    @And("the Epic contains {int} Story tickets")
    public void addStoriesToEpic(int storyCount) {
        Epic epic = (Epic) currentTicket;
        storyTickets = new ArrayList<>();
        Developer assignedBy = new Developer("SystemUser");

        for (int i = 0; i < storyCount; i++) {
            Story story = new Story(
                    "Feature details for story " + (i + 1),
                    "Story",
                    "Story " + (i + 1),
                    assignedBy,
                    Priority.MEDIUM
            );
            board.addTicket(story);
            epic.addStory(story);
            storyTickets.add(story);
        }

        Assertions.assertEquals(storyCount, epic.getStories().size(),
                "Epic should contain " + storyCount + " stories");
    }

    @When("stories are marked as complete")
    public void markStoriesAsComplete() {
        for (Ticket story : storyTickets) {
            board.moveTicket(story, ColumnType.DONE);
        }
    }

    @Then("Epic column reflects completed stories")
    public void verifyEpicReflectsCompletedStories() {
        Epic epic = (Epic) currentTicket;
        Assertions.assertTrue(epic.getStories().stream().allMatch(s -> s.getStatus() == ColumnType.DONE),
                "Every story in the epic should be Done");
        Assertions.assertTrue(board.getTicketsByColumn(ColumnType.DONE).containsAll(epic.getStories()));
    }
}
