package ticketsystem.tickets;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import ticketsystem.developer.Developer;

import java.util.ArrayList;
import java.util.List;

@Entity
@DiscriminatorValue("EPIC")
public class Epic extends Ticket {
    private String epicGoals;
    private String releaseName;

    // Stories and bug fixes share the tickets table, so one collection holds both
    // and the getters below split it by type.
    @OneToMany(mappedBy = "epic")
    private List<Ticket> children = new ArrayList<>();

    protected Epic() {
    }

    public Epic(String epicGoals, String releaseName, String featureType, String taskDescription,
                Developer assignedBy, Priority priority) {
        super(featureType, taskDescription, assignedBy, priority);
        this.epicGoals = epicGoals;
        this.releaseName = releaseName;
    }

    public String getEpicGoals() { return epicGoals; }
    public String getReleaseName() { return releaseName; }

    public void addStory(Story story) { addChild(story); }
    public void addBugFix(BugFix bugFix) { addChild(bugFix); }

    public void removeChild(Ticket child) {
        children.remove(child);
        child.setEpic(null);
    }

    // Unlinks every child, e.g. before the epic is deleted. The children themselves stay.
    public void releaseChildren() {
        children.forEach(child -> child.setEpic(null));
        children.clear();
    }

    public List<Story> getStories() {
        return children.stream().filter(Story.class::isInstance).map(Story.class::cast).toList();
    }

    public List<BugFix> getBugFixes() {
        return children.stream().filter(BugFix.class::isInstance).map(BugFix.class::cast).toList();
    }

    private void addChild(Ticket child) {
        if (child.getEpic() != null) {
            child.getEpic().removeChild(child);
        }
        children.add(child);
        child.setEpic(this);
    }
}
