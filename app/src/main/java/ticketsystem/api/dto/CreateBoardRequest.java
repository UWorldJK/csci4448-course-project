package ticketsystem.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import ticketsystem.board.ColumnType;

import java.util.List;

public record CreateBoardRequest(
        @NotBlank String name,
        @NotEmpty List<ColumnType> columns,
        List<Long> developerIds
) {}
