package ticketsystem.api.dto;

import jakarta.validation.constraints.NotNull;
import ticketsystem.board.ColumnType;

public record MoveTicketRequest(@NotNull ColumnType status) {}
