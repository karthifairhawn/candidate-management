package com.hiring.candidate.features.candidates.dao;

import com.hiring.candidate.features.candidates.entity.CandidateStage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CandidateStageDao extends JpaRepository<CandidateStage, Long> {

    List<CandidateStage> findByOrganisationIdOrderBySortOrderAscIdAsc(Long organisationId);

    Optional<CandidateStage> findByIdAndOrganisationId(Long id, Long organisationId);

    boolean existsByOrganisationIdAndStageKeyIgnoreCase(Long organisationId, String stageKey);
}
