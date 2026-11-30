package ticketsystem.exceptions;

public class DeveloperNotFoundException extends RuntimeException {
    public DeveloperNotFoundException(Long id) {
        super("Developer " + id + " not found");
    }
}
