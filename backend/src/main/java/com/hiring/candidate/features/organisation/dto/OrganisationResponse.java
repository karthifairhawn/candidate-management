package com.hiring.candidate.features.organisation.dto;

import com.hiring.candidate.features.organisation.entity.Organisation;

import java.time.Instant;

public record OrganisationResponse(
        Long id,
        String name,
        String domain,
        String industry,
        String description,
        Instant createdAt,
        Instant updatedAt
) {
    public static OrganisationResponse from(Organisation org) {
        return new OrganisationResponse(
                org.getId(),
                org.getName(),
                org.getDomain(),
                org.getIndustry(),
                org.getDescription(),
                org.getCreatedAt(),
                org.getUpdatedAt()
        );
    }
}
