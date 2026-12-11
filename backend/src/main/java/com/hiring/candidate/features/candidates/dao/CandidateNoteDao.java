package com.hiring.candidate.features.candidates.dao;

import com.hiring.candidate.features.candidates.entity.CandidateNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CandidateNoteDao extends JpaRepository<CandidateNote, Long> {

    List<CandidateNote> findByCandidateIdOrderByCreatedAtDesc(Long candidateId);

    List<CandidateNote> findTop5ByCandidateOrganisationIdOrderByCreatedAtDesc(Long organisationId);

    long countByCandidateOrganisationId(Long organisationId);

    Optional<CandidateNote> findByIdAndCandidateId(Long id, Long candidateId);

    void deleteByCandidateId(Long candidateId);
}
