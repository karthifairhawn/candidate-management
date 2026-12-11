package com.hiring.candidate.features.candidates.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CandidateNoteRequest(
        @NotBlank(message = "Note content is required")
        @Size(max = 2000, message = "Note must be at most 2000 characters")
        String content
) {
}
