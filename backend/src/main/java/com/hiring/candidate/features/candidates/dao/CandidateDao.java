package com.hiring.candidate.features.candidates.dao;

import com.hiring.candidate.features.candidates.entity.Candidate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CandidateDao extends JpaRepository<Candidate, Long>, JpaSpecificationExecutor<Candidate> {

    Optional<Candidate> findByIdAndOrganisationId(Long id, Long organisationId);

    List<Candidate> findByOrganisationIdOrderByCreatedAtDesc(Long organisationId);

    @Query("""
            SELECT COUNT(c) > 0 FROM Candidate c
            WHERE c.organisation.id = :orgId
              AND (:excludeId IS NULL OR c.id <> :excludeId)
              AND (LOWER(c.email) = LOWER(:email) OR LOWER(c.secondaryEmail) = LOWER(:email))
            """)
    boolean existsDuplicateEmail(
            @Param("orgId") Long orgId,
            @Param("email") String email,
            @Param("excludeId") Long excludeId
    );

    @Query("""
            SELECT COUNT(c) > 0 FROM Candidate c
            WHERE c.organisation.id = :orgId
              AND (:excludeId IS NULL OR c.id <> :excludeId)
              AND (c.phone = :phone OR c.secondaryPhone = :phone)
            """)
    boolean existsDuplicatePhone(
            @Param("orgId") Long orgId,
            @Param("phone") String phone,
            @Param("excludeId") Long excludeId
    );

    @Modifying
    @Query("UPDATE Candidate c SET c.status = :newStageKey WHERE c.organisation.id = :orgId AND c.status = :oldStageKey")
    void reassignStage(
            @Param("orgId") Long orgId,
            @Param("oldStageKey") String oldStageKey,
            @Param("newStageKey") String newStageKey
    );
}
