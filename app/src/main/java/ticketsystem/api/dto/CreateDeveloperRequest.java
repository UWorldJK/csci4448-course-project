package ticketsystem.api.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateDeveloperRequest(@NotBlank String name) {}
