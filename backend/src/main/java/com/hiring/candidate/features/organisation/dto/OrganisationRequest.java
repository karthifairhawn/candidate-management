package com.hiring.candidate.features.organisation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OrganisationRequest(
        @NotBlank(message = "Organisation name is required")
        @Size(max = 150, message = "Organisation name must be at most 150 characters")
        String name,

        @Size(max = 150, message = "Domain must be at most 150 characters")
        String domain,

        @Size(max = 100, message = "Industry must be at most 100 characters")
        String industry,

        @Size(max = 500, message = "Description must be at most 500 characters")
        String description
) {
}
