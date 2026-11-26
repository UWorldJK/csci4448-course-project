package ticketsystem.api.dto;

import ticketsystem.board.Board;
import ticketsystem.board.ColumnType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Every column on the board is present, in ColumnType order, even when empty.
public record BoardResponse(
        Long id,
        String name,
        Map<ColumnType, List<TicketSummary>> columns,
        List<DeveloperResponse> developers
) {
    public static BoardResponse from(Board board) {
        Map<ColumnType, List<TicketSummary>> columns = new LinkedHashMap<>();
        for (ColumnType column : board.getColumns()) {
            columns.put(column, board.getTicketsByColumn(column).stream().map(TicketSummary::from).toList());
        }
        return new BoardResponse(
                board.getId(),
                board.getName(),
                columns,
                board.getDevs().stream().map(DeveloperResponse::from).toList()
        );
    }
}
