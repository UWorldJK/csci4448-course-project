package ticketsystem.api.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import ticketsystem.tickets.Priority;

import java.time.OffsetDateTime;

// The "type" field in the JSON picks which record Jackson builds.
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
    @JsonSubTypes.Type(value = CreateStoryRequest.class, name = "STORY"),
    @JsonSubTypes.Type(value = CreateBugFixRequest.class, name = "BUG_FIX"),
    @JsonSubTypes.Type(value = CreateEpicRequest.class, name = "EPIC")

})
// Sealed means that only the permitted classes can implement the interface. So
// for example here we are saying on the Story, Epic, and BugFix can implement
// the CreateTicketRequest interface
public sealed interface CreateTicketRequest
    permits CreateStoryRequest, CreateBugFixRequest, CreateEpicRequest {

  String title();

  String description();

  String featureType();

  Priority priority();

  Long assignedById();

  OffsetDateTime dueDate();

  Integer pointValue();
}
