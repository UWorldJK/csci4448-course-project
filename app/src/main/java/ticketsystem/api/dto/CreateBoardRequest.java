package ticketsystem.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import ticketsystem.board.ColumnType;

import java.util.List;

public record CreateBoardRequest(
    // Jakarta annotations do validation of the request object
    // so for example this says we have a record object that is our Request
    // we take a non blank string and a non empty list of columns
    @NotBlank String name,
    @NotEmpty List<ColumnType> columns,
    List<Long> developerIds) {
}
