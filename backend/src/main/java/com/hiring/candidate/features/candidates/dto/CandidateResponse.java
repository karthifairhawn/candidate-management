package com.hiring.candidate.features.candidates.dto;

import com.hiring.candidate.components.security.UserPrincipal;
import com.hiring.candidate.features.candidates.entity.Candidate;
import com.hiring.candidate.features.candidates.entity.CandidateStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record CandidateResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String secondaryEmail,
        String phone,
        String secondaryPhone,
        String currentTitle,
        String location,
        String skills,
        Integer experienceYears,
        String status,
        String notes,
        LocalDate dateOfBirth,
        String gender,
        String nationality,
        String linkedinUrl,
        String githubUrl,
        String portfolioUrl,
        BigDecimal currentSalaryAmount,
        String currentSalaryCurrency,
        Long ownerId,
        boolean canViewSalary,
        Instant createdAt,
        Instant updatedAt
) {
    public static CandidateResponse from(Candidate c, UserPrincipal principal) {
        boolean isAdmin = "ADMIN".equals(principal.role());
        boolean isOwner = c.getOwnerId() != null && c.getOwnerId().equals(principal.userId());
        boolean canViewSalary = isAdmin || isOwner;

        return new CandidateResponse(
                c.getId(),
                c.getFirstName(),
                c.getLastName(),
                c.getEmail(),
                c.getSecondaryEmail(),
                c.getPhone(),
                c.getSecondaryPhone(),
                c.getCurrentTitle(),
                c.getLocation(),
                c.getSkills(),
                c.getExperienceYears(),
                c.getStatus(),
                c.getNotes(),
                isAdmin ? c.getDateOfBirth() : null,
                isAdmin ? c.getGender() : null,
                c.getNationality(),
                c.getLinkedinUrl(),
                c.getGithubUrl(),
                c.getPortfolioUrl(),
                canViewSalary ? c.getCurrentSalaryAmount() : null,
                canViewSalary ? c.getCurrentSalaryCurrency() : null,
                c.getOwnerId(),
                canViewSalary,
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }
}
