package ticketsystem.api.dto;

import ticketsystem.developer.Developer;

public record DeveloperResponse(Long id, String name) {
    public static DeveloperResponse from(Developer developer) {
        return developer == null ? null : new DeveloperResponse(developer.getId(), developer.getName());
    }
}
