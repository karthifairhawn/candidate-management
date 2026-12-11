package com.hiring.candidate.features.candidates.service.contracts;

import com.hiring.candidate.features.candidates.dto.CandidateStageRequest;
import com.hiring.candidate.features.candidates.dto.CandidateStageResponse;

import java.util.List;

public interface CandidateStageService {

    List<CandidateStageResponse> listStages(Long organisationId);

    String getDefaultStageKey(Long organisationId);

    CandidateStageResponse createStage(Long organisationId, CandidateStageRequest request);

    CandidateStageResponse updateStage(Long organisationId, Long stageId, CandidateStageRequest request);

    void deleteStage(Long organisationId, Long stageId);
}
