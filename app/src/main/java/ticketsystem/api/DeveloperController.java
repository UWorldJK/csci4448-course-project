package ticketsystem.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ticketsystem.api.dto.CreateDeveloperRequest;
import ticketsystem.api.dto.DeveloperResponse;
import ticketsystem.facade.TicketManagementFacade;

import java.util.List;

@RestController
@RequestMapping("/api/developers")
public class DeveloperController {
    private final TicketManagementFacade facade;

    public DeveloperController(TicketManagementFacade facade) {
        this.facade = facade;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeveloperResponse create(@Valid @RequestBody CreateDeveloperRequest body) {
        return facade.createDeveloper(body.name());
    }

    @GetMapping
    public List<DeveloperResponse> list() {
        return facade.listDevelopers();
    }
}
