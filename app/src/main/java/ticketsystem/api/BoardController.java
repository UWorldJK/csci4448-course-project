package ticketsystem.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ticketsystem.api.dto.BoardResponse;
import ticketsystem.api.dto.CreateBoardRequest;
import ticketsystem.api.dto.CreateTicketRequest;
import ticketsystem.api.dto.DeveloperIdRequest;
import ticketsystem.api.dto.TicketResponse;
import ticketsystem.api.dto.TicketSummary;
import ticketsystem.board.ColumnType;
import ticketsystem.facade.TicketManagementFacade;

import java.util.List;

// The rest controller lists all of our endpoints and the inputs we expect
// so for example the {id} maps to a @PathVariable Long id
// for each of our endpoints we interact directly with the facade which makes it easier to understand
@RestController
@RequestMapping("/api/boards")
public class BoardController {
  private final TicketManagementFacade facade;

  public BoardController(TicketManagementFacade facade) {
    this.facade = facade;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public BoardResponse create(@Valid @RequestBody CreateBoardRequest body) {
    return facade.createBoard(body);
  }

  @GetMapping
  public List<BoardResponse> list() {
    return facade.listBoards();
  }

  @GetMapping("/{id}")
  public BoardResponse get(@PathVariable Long id) {
    return facade.getBoard(id);
  }

  @GetMapping("/{id}/columns/{column}")
  public List<TicketSummary> column(@PathVariable Long id, @PathVariable ColumnType column) {
    return facade.getColumn(id, column);
  }

  @PostMapping("/{id}/tickets")
  @ResponseStatus(HttpStatus.CREATED)
  public TicketResponse createTicket(@PathVariable Long id, @Valid @RequestBody CreateTicketRequest body) {
    return facade.createTicket(id, body);
  }

  @PostMapping("/{id}/developers")
  public BoardResponse addDeveloper(@PathVariable Long id, @Valid @RequestBody DeveloperIdRequest body) {
    return facade.addDeveloperToBoard(id, body.developerId());
  }

  @PostMapping("/{id}/export")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void export(@PathVariable Long id) {
    facade.exportBoard(id);
  }
}
