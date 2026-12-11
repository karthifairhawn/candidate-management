package com.hiring.candidate.components.security;

public record UserPrincipal(
        Long userId,
        String email,
        Long organisationId,
        String role
) {
}
