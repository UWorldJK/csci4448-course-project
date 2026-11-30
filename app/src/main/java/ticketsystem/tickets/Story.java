package ticketsystem.tickets;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import ticketsystem.developer.Developer;

@Entity
@DiscriminatorValue("STORY")
public class Story extends Ticket {
    private String featureDetails;

    protected Story() {
    }

    public Story(String featureDetails, String featureType, String taskDescription, Developer assignedBy, Priority priority) {
        super(featureType, taskDescription, assignedBy, priority);
        this.featureDetails = featureDetails;
    }

    public String getFeatureDetails() { return featureDetails; }
}
