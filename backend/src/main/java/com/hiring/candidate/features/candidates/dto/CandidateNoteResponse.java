package com.hiring.candidate.features.candidates.dto;

import com.hiring.candidate.features.candidates.entity.CandidateNote;

import java.time.Instant;

public record CandidateNoteResponse(
        Long id,
        Long authorId,
        String authorName,
        String content,
        Instant createdAt
) {
    public static CandidateNoteResponse from(CandidateNote note) {
        return new CandidateNoteResponse(
                note.getId(),
                note.getAuthorId(),
                note.getAuthorName(),
                note.getContent(),
                note.getCreatedAt()
        );
    }
}
