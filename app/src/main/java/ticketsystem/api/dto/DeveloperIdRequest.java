package ticketsystem.api.dto;

import jakarta.validation.constraints.NotNull;

// Body for assigning a ticket and for adding a developer to a board.
public record DeveloperIdRequest(@NotNull Long developerId) {}
