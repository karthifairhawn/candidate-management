package com.hiring.candidate.features.candidates.dto;

import com.hiring.candidate.features.candidates.entity.CandidateAttachment;

import java.time.Instant;

public record CandidateAttachmentResponse(
        Long id,
        String category,
        String fileName,
        String contentType,
        Long fileSize,
        String uploadedByName,
        Instant uploadedAt
) {
    public static CandidateAttachmentResponse from(CandidateAttachment att) {
        return new CandidateAttachmentResponse(
                att.getId(),
                att.getCategory(),
                att.getFileName(),
                att.getContentType(),
                att.getFileSize(),
                att.getUploadedByName(),
                att.getUploadedAt()
        );
    }
}
