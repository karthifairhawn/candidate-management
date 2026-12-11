package com.hiring.candidate.features.candidates.dao;

import com.hiring.candidate.features.candidates.entity.Candidate;
import com.hiring.candidate.features.candidates.entity.CandidateStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class CandidateSpecifications {

    private CandidateSpecifications() {
    }

    public static Specification<Candidate> withFilters(
            Long organisationId,
            String query,
            String status,
            String skills,
            Integer minExperience,
            Integer maxExperience,
            String location
    ) {
        return (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("organisation").get("id"), organisationId));

            // Search explicitly excludes sensitive/compliance fields such as gender & dateOfBirth
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("firstName")), pattern),
                        cb.like(cb.lower(root.get("lastName")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("secondaryEmail"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("skills"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("currentTitle"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("location"), "")), pattern)
                ));
            }

            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status.trim()));
            }

            if (skills != null && !skills.isBlank()) {
                for (String token : skills.split(",")) {
                    String trimmed = token.trim().toLowerCase();
                    if (!trimmed.isEmpty()) {
                        predicates.add(cb.like(
                                cb.lower(cb.coalesce(root.get("skills"), "")),
                                "%" + trimmed + "%"
                        ));
                    }
                }
            }

            if (minExperience != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("experienceYears"), minExperience));
            }

            if (maxExperience != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("experienceYears"), maxExperience));
            }

            if (location != null && !location.isBlank()) {
                String locPattern = "%" + location.trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(cb.coalesce(root.get("location"), "")), locPattern));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
