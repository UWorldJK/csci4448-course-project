package ticketsystem.exceptions;

public class BoardNotFoundException extends RuntimeException {
    public BoardNotFoundException(Long id) {
        super("Board " + id + " not found");
    }
}
