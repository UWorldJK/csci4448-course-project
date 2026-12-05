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
// The RESTCONTROLLER annotation marks the class as a REST controller
// What his means is that it is going to handle incoming web requests and serialize return values
@RestController
// RequestMapping sets the base URL path
@RequestMapping("/api/boards")
public class BoardController {
  private final TicketManagementFacade facade;

  // We interface with the facade to avoid having to do all types of complex
  // operations to handle requests
  public BoardController(TicketManagementFacade facade) {
    this.facade = facade;
  }

  // POST REQUESTS TO URL /api/boards get mapped here.
  @PostMapping
  // Because we are doing a POST and creating a resource we are going to return a
  // CREATED status which is 201
  @ResponseStatus(HttpStatus.CREATED)
  // @Valid is going to handle validation rules of what comes in with this request
  // for example in the DTO (Data Transfer Object) we see that we set a @NotBlank
  // and @NonEmpty validation
  // the @RequestBody tells Java to seralize the request into the
  // CreateBoardRequest object
  public BoardResponse create(@Valid @RequestBody CreateBoardRequest body) {
    return facade.createBoard(body);
  }

  // same as the POSTMAPPING this is just for a Get
  @GetMapping
  public List<BoardResponse> list() {
    return facade.listBoards();
  }

  // Adding this path variable says we are going to have a dynamic mapping so
  // so like /api/board/5
  @GetMapping("/{id}")
  // the @PathVariable is going to extract this from the mapping so it gets the id
  public BoardResponse get(@PathVariable Long id) {
    return facade.getBoard(id);
  }

  // Same thing as below except now we are going to have two variables
  @GetMapping("/{id}/columns/{column}")
  public List<TicketSummary> column(@PathVariable Long id, @PathVariable ColumnType column) {
    return facade.getColumn(id, column);
  }

  // Every response gets not only a response body but also a code
  @PostMapping("/{id}/tickets")
  @ResponseStatus(HttpStatus.CREATED)
  // What happens here is actually quite interesting, so we are going to use
  // Jackson polymorphic so we deserialize into the correct request that
  // implements the CreateTicketRequest
  public TicketResponse createTicket(@PathVariable Long id, @Valid @RequestBody CreateTicketRequest body) {
    // Jackson is then going to serialize this TicketResponse
    return facade.createTicket(id, body);
  }

  @PostMapping("/{id}/developers")
  public BoardResponse addDeveloper(@PathVariable Long id, @Valid @RequestBody DeveloperIdRequest body) {
    return facade.addDeveloperToBoard(id, body.developerId());
  }
}
