package ticketsystem.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import ticketsystem.board.ColumnType;
import ticketsystem.tickets.BugFix;
import ticketsystem.tickets.Epic;
import ticketsystem.tickets.Priority;
import ticketsystem.tickets.Story;
import ticketsystem.tickets.Ticket;

import java.time.OffsetDateTime;
import java.util.List;

// Fields that are null (e.g. bugDescription on a story) are left out of the JSON.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TicketResponse(
        Long id,
        TicketType type,
        String title,
        String description,
        String featureType,
        ColumnType status,
        Priority priority,
        Long boardId,
        DeveloperResponse assignee,
        DeveloperResponse assignedBy,
        OffsetDateTime dueDate,
        Integer pointValue,
        Long epicId,
        String featureDetails,
        String bugDescription,
        String epicGoals,
        String releaseName,
        List<Long> storyIds,
        List<Long> bugFixIds
) {
    public static TicketResponse from(Ticket t) {
        String featureDetails = t instanceof Story s ? s.getFeatureDetails() : null;
        String bugDescription = t instanceof BugFix b ? b.getBugDescription() : null;
        Epic epic = t instanceof Epic e ? e : null;

        return new TicketResponse(
                t.getId(),
                TicketType.of(t),
                t.getTitle(),
                t.getTaskDescription(),
                t.getFeatureType(),
                t.getStatus(),
                t.getPriority(),
                t.getBoard() == null ? null : t.getBoard().getId(),
                DeveloperResponse.from(t.getAssignee()),
                DeveloperResponse.from(t.getAssignedBy()),
                t.getDueDate(),
                t.getPointValue(),
                t.getEpic() == null ? null : t.getEpic().getId(),
                featureDetails,
                bugDescription,
                epic == null ? null : epic.getEpicGoals(),
                epic == null ? null : epic.getReleaseName(),
                epic == null ? null : epic.getStories().stream().map(Ticket::getId).toList(),
                epic == null ? null : epic.getBugFixes().stream().map(Ticket::getId).toList()
        );
    }
}
