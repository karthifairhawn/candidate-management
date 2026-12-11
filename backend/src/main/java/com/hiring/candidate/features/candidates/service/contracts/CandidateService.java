package com.hiring.candidate.features.candidates.service.contracts;

import com.hiring.candidate.components.security.UserPrincipal;
import com.hiring.candidate.features.candidates.dto.CandidateAttachmentResponse;
import com.hiring.candidate.features.candidates.dto.CandidateNoteRequest;
import com.hiring.candidate.features.candidates.dto.CandidateNoteResponse;
import com.hiring.candidate.features.candidates.dto.CandidateRequest;
import com.hiring.candidate.features.candidates.dto.CandidateResponse;
import com.hiring.candidate.features.candidates.dto.OverviewResponse;
import com.hiring.candidate.features.candidates.entity.CandidateAttachment;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CandidateService {

    CandidateResponse create(UserPrincipal principal, CandidateRequest request);

    List<CandidateResponse> list(
            UserPrincipal principal,
            String query,
            String status,
            String skills,
            Integer minExperience,
            Integer maxExperience,
            String location
    );

    CandidateResponse getById(UserPrincipal principal, Long id);

    CandidateResponse update(UserPrincipal principal, Long id, CandidateRequest request);

    void delete(UserPrincipal principal, Long id);

    List<CandidateNoteResponse> listNotes(UserPrincipal principal, Long candidateId);

    CandidateNoteResponse addNote(UserPrincipal principal, Long candidateId, CandidateNoteRequest request);

    void deleteNote(UserPrincipal principal, Long candidateId, Long noteId);

    List<CandidateAttachmentResponse> listAttachments(UserPrincipal principal, Long candidateId);

    CandidateAttachmentResponse uploadAttachment(
            UserPrincipal principal,
            Long candidateId,
            MultipartFile file,
            String category
    );

    CandidateAttachment getAttachmentForDownload(UserPrincipal principal, Long candidateId, Long attachmentId);

    void deleteAttachment(UserPrincipal principal, Long candidateId, Long attachmentId);

    OverviewResponse getOverview(UserPrincipal principal);
}
