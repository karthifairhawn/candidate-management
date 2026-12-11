package com.hiring.candidate.features.candidates.dto;

import java.time.Instant;
import java.util.List;

public record OverviewResponse(
        long totalCandidates,
        long addedThisWeek,
        long activePipelineCount,
        long hiredCount,
        long rejectedCount,
        long candidatesWithResume,
        long totalNotes,
        long teamMemberCount,
        List<StageMetric> stageBreakdown,
        List<SkillMetric> topSkills,
        List<RecentCandidateItem> recentCandidates,
        List<RecentNoteItem> recentNotes,
        List<RecruiterMetric> recruiterWorkload
) {
    public record StageMetric(
            String stageKey,
            String name,
            String color,
            long count
    ) {}

    public record SkillMetric(
            String skill,
            long count
    ) {}

    public record RecentCandidateItem(
            Long id,
            String firstName,
            String lastName,
            String currentTitle,
            String location,
            String status,
            boolean hasResume,
            Instant createdAt
    ) {}

    public record RecentNoteItem(
            Long id,
            Long candidateId,
            String candidateName,
            String authorName,
            String content,
            Instant createdAt
    ) {}

    public record RecruiterMetric(
            Long userId,
            String name,
            String role,
            long candidateCount
    ) {}
}
