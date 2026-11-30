package ticketsystem.api.dto;

import jakarta.validation.constraints.PositiveOrZero;
import ticketsystem.tickets.Priority;

import java.time.OffsetDateTime;

// Fields left out (null) keep their current value.
public record UpdateTicketRequest(
        String title,
        String description,
        Priority priority,
        OffsetDateTime dueDate,
        @PositiveOrZero Integer pointValue
) {}
