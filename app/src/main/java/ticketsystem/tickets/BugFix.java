package ticketsystem.tickets;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import ticketsystem.developer.Developer;

@Entity
@DiscriminatorValue("BUG_FIX")
public class BugFix extends Ticket {
    private String bugDescription;

    protected BugFix() {
    }

    public BugFix(String bugDescription, String featureType, String taskDescription, Developer assignedBy, Priority priority) {
        super(featureType, taskDescription, assignedBy, priority);
        this.bugDescription = bugDescription;
    }

    public String getBugDescription() { return bugDescription; }
}
