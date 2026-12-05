package ticketsystem.factory;

import org.springframework.stereotype.Component;
import ticketsystem.api.dto.CreateBugFixRequest;
import ticketsystem.api.dto.CreateEpicRequest;
import ticketsystem.api.dto.CreateStoryRequest;
import ticketsystem.api.dto.CreateTicketRequest;
import ticketsystem.developer.Developer;
import ticketsystem.tickets.*;

@Component
public class TicketFactory {
  public TicketFactory() {
  }

  // Builds the right subclass for a create request. The request type is sealed,
  // so
  // adding a new ticket type without a case here is a compile error.
  public Ticket create(CreateTicketRequest request, Developer assignedBy) {
    Ticket ticket = switch (request) {
      // Spring does not automatically know how to map a DTO to an Entity
      // So here we are going to effectively pull what we want out of the request to
      // make the ticket
      case CreateStoryRequest r -> createStory(r.featureDetails(), r.featureType(), r.description(),
          assignedBy, r.priority());
      case CreateBugFixRequest r -> createBugFix(r.bugDescription(), r.featureType(), r.description(),
          assignedBy, r.priority());
      case CreateEpicRequest r -> createEpic(r.epicGoals(), r.releaseName(), r.featureType(), r.description(),
          assignedBy, r.priority());
    };
    ticket.setTitle(request.title());
    ticket.setDueDate(request.dueDate());
    ticket.setPointValue(request.pointValue());
    return ticket;
  }

  public Ticket createEpic(String epicGoals, String releaseName, String featureType, String taskDescription,
      Developer assignedBy, Priority priority) {
    return new Epic(epicGoals, releaseName, featureType, taskDescription, assignedBy, priority);
  }

  public Ticket createStory(String featureDetails, String featureType, String taskDescription,
      Developer assignedBy, Priority priority) {
    return new Story(featureDetails, featureType, taskDescription, assignedBy, priority);
  }

  public Ticket createBugFix(String bugDescription, String featureType, String taskDescription,
      Developer assignedBy, Priority priority) {
    return new BugFix(bugDescription, featureType, taskDescription, assignedBy, priority);
  }
}
