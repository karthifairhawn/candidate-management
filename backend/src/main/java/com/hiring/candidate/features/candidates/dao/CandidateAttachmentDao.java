package com.hiring.candidate.features.candidates.dao;

import com.hiring.candidate.features.candidates.entity.CandidateAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface CandidateAttachmentDao extends JpaRepository<CandidateAttachment, Long> {

    List<CandidateAttachment> findByCandidateIdOrderByUploadedAtDesc(Long candidateId);

    Optional<CandidateAttachment> findByIdAndCandidateId(Long id, Long candidateId);

    void deleteByCandidateId(Long candidateId);

    @Query("""
            SELECT DISTINCT a.candidate.id FROM CandidateAttachment a
            WHERE a.candidate.organisation.id = :orgId
              AND a.category = 'RESUME'
            """)
    Set<Long> findCandidateIdsWithResumeByOrganisationId(@Param("orgId") Long orgId);
}
