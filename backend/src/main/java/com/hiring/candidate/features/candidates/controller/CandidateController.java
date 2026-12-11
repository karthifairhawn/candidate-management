package com.hiring.candidate.features.candidates.controller;

import com.hiring.candidate.components.security.UserPrincipal;
import com.hiring.candidate.features.candidates.dto.CandidateAttachmentResponse;
import com.hiring.candidate.features.candidates.dto.CandidateNoteRequest;
import com.hiring.candidate.features.candidates.dto.CandidateNoteResponse;
import com.hiring.candidate.features.candidates.dto.CandidateRequest;
import com.hiring.candidate.features.candidates.dto.CandidateResponse;
import com.hiring.candidate.features.candidates.dto.OverviewResponse;
import com.hiring.candidate.features.candidates.entity.CandidateAttachment;
import com.hiring.candidate.features.candidates.service.contracts.CandidateService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/candidates")
public class CandidateController {

    private final CandidateService candidateService;

    public CandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CandidateResponse create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CandidateRequest request) {
        return candidateService.create(principal, request);
    }

    @GetMapping
    public List<CandidateResponse> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String skills,
            @RequestParam(required = false) Integer minExperience,
            @RequestParam(required = false) Integer maxExperience,
            @RequestParam(required = false) String location) {
        return candidateService.list(principal, query, status, skills, minExperience, maxExperience, location);
    }

    @GetMapping("/overview")
    public OverviewResponse overview(@AuthenticationPrincipal UserPrincipal principal) {
        return candidateService.getOverview(principal);
    }

    @GetMapping("/{id}")
    public CandidateResponse getById(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return candidateService.getById(principal, id);
    }

    @PutMapping("/{id}")
    public CandidateResponse update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CandidateRequest request) {
        return candidateService.update(principal, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        candidateService.delete(principal, id);
    }

    // Recruiter Notes
    @GetMapping("/{id}/notes")
    public List<CandidateNoteResponse> listNotes(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return candidateService.listNotes(principal, id);
    }

    @PostMapping("/{id}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public CandidateNoteResponse addNote(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CandidateNoteRequest request) {
        return candidateService.addNote(principal, id, request);
    }

    @DeleteMapping("/{id}/notes/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNote(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long noteId) {
        candidateService.deleteNote(principal, id, noteId);
    }

    // File Attachments (Resume & Additional Attachments)
    @GetMapping("/{id}/attachments")
    public List<CandidateAttachmentResponse> listAttachments(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return candidateService.listAttachments(principal, id);
    }

    @PostMapping(value = "/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CandidateAttachmentResponse uploadAttachment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "category", defaultValue = "OTHER") String category) {
        return candidateService.uploadAttachment(principal, id, file, category);
    }

    @GetMapping("/{id}/attachments/{attachmentId}/download")
    public ResponseEntity<byte[]> downloadAttachment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long attachmentId) {
        CandidateAttachment attachment = candidateService.getAttachmentForDownload(principal, id, attachmentId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + attachment.getFileName() + "\"")
                .contentType(MediaType.parseMediaType(attachment.getContentType()))
                .body(attachment.getData());
    }

    @DeleteMapping("/{id}/attachments/{attachmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAttachment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long attachmentId) {
        candidateService.deleteAttachment(principal, id, attachmentId);
    }
}
