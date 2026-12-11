package com.hiring.candidate.features.users.dto;

import com.hiring.candidate.features.users.entity.Role;
import com.hiring.candidate.features.users.entity.User;

import java.time.Instant;

public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        Role role,
        Long organisationId,
        boolean passwordSet,
        Instant createdAt,
        Instant updatedAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole(),
                user.getOrganisation().getId(),
                user.getPasswordHash() != null && !user.getPasswordHash().isBlank(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
