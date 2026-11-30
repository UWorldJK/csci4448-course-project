package ticketsystem.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import ticketsystem.tickets.Priority;

import java.time.OffsetDateTime;

public record CreateBugFixRequest(
        @NotBlank String title,
        String description,
        @NotBlank String featureType,
        @NotNull Priority priority,
        @NotNull Long assignedById,
        OffsetDateTime dueDate,
        @PositiveOrZero Integer pointValue,
        Long epicId,
        @NotBlank String bugDescription
) implements CreateTicketRequest {}
