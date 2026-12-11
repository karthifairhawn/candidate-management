package com.hiring.candidate.features.candidates.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CandidateStageRequest(
        @NotBlank(message = "Stage name is required")
        @Size(max = 60, message = "Stage name must be at most 60 characters")
        String name,

        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color must be a valid hex code (e.g. #6366F1)")
        String color,

        Integer sortOrder,

        Boolean isDefault
) {
}
