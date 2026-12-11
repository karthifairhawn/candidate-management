package com.hiring.candidate.features.candidates.dto;

import com.hiring.candidate.features.candidates.entity.CandidateStage;

public record CandidateStageResponse(
        Long id,
        String name,
        String stageKey,
        String color,
        Integer sortOrder,
        boolean isDefault
) {
    public static CandidateStageResponse from(CandidateStage stage) {
        return new CandidateStageResponse(
                stage.getId(),
                stage.getName(),
                stage.getStageKey(),
                stage.getColor(),
                stage.getSortOrder(),
                stage.isDefault()
        );
    }
}
