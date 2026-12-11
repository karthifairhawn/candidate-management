package com.hiring.candidate.features.users.dto;

import com.hiring.candidate.features.organisation.dto.OrganisationResponse;

public record AuthResponse(
        String token,
        UserResponse user,
        OrganisationResponse organisation
) {
}
