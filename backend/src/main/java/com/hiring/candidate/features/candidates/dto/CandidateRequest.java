package com.hiring.candidate.features.candidates.dto;

import com.hiring.candidate.features.candidates.entity.CandidateStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CandidateRequest(
        @NotBlank(message = "First name is required")
        @Size(max = 100)
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100)
        String lastName,

        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        @Size(max = 150)
        String email,

        @Email(message = "Secondary email must be a valid email address")
        @Size(max = 150)
        String secondaryEmail,

        @Pattern(
                regexp = "^$|\\+[1-9]\\d{6,14}$",
                message = "Phone must be in E.164 format (e.g. +14155552671)"
        )
        String phone,

        @Pattern(
                regexp = "^$|\\+[1-9]\\d{6,14}$",
                message = "Secondary phone must be in E.164 format (e.g. +14155552671)"
        )
        String secondaryPhone,

        @Size(max = 150)
        String currentTitle,

        @Size(max = 150)
        String location,

        @Size(max = 500)
        String skills,

        @Min(value = 0, message = "Experience years cannot be negative")
        @Max(value = 70, message = "Experience years must be 70 or less")
        Integer experienceYears,

        @Size(max = 60)
        String status,

        @Size(max = 1000)
        String notes,

        LocalDate dateOfBirth,

        @Size(max = 40)
        String gender,

        @Size(max = 80)
        String nationality,

        @Pattern(
                regexp = "^$|https?://([a-zA-Z0-9-]+\\.)?linkedin\\.com/.*$",
                message = "LinkedIn URL must be a valid linkedin.com link"
        )
        @Size(max = 300)
        String linkedinUrl,

        @Pattern(
                regexp = "^$|https?://(www\\.)?github\\.com/.*$",
                message = "GitHub URL must be a valid github.com link"
        )
        @Size(max = 300)
        String githubUrl,

        @Pattern(
                regexp = "^$|https?://.*$",
                message = "Portfolio URL must start with http:// or https://"
        )
        @Size(max = 300)
        String portfolioUrl,

        @DecimalMin(value = "0.0", inclusive = true, message = "Salary amount cannot be negative")
        BigDecimal currentSalaryAmount,

        @Size(max = 10)
        String currentSalaryCurrency
) {
}
