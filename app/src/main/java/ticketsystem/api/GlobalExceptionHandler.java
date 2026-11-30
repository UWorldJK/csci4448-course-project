package ticketsystem.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ticketsystem.exceptions.BoardNotFoundException;
import ticketsystem.exceptions.DeveloperNotFoundException;
import ticketsystem.exceptions.InvalidMoveException;
import ticketsystem.exceptions.TicketNotFoundException;

// Turns domain exceptions into RFC 9457 problem responses. Validation failures and
// unreadable JSON already return 400 without a handler here.
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({TicketNotFoundException.class, BoardNotFoundException.class,
            DeveloperNotFoundException.class})
    ProblemDetail notFound(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(InvalidMoveException.class)
    ProblemDetail conflict(InvalidMoveException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
