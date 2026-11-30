package ticketsystem.exceptions;

// A request that breaks a board rule, e.g. moving a ticket to a column the board doesn't have.
public class InvalidMoveException extends RuntimeException {
    public InvalidMoveException(String message) {
        super(message);
    }
}
