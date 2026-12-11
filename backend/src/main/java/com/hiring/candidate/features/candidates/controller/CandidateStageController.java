package com.hiring.candidate.features.candidates.controller;

import com.hiring.candidate.components.security.UserPrincipal;
import com.hiring.candidate.features.candidates.dto.CandidateStageRequest;
import com.hiring.candidate.features.candidates.dto.CandidateStageResponse;
import com.hiring.candidate.features.candidates.service.contracts.CandidateStageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/candidate-stages")
public class CandidateStageController {

    private final CandidateStageService stageService;

    public CandidateStageController(CandidateStageService stageService) {
        this.stageService = stageService;
    }

    @GetMapping
    public List<CandidateStageResponse> list(@AuthenticationPrincipal UserPrincipal principal) {
        return stageService.listStages(principal.organisationId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public CandidateStageResponse create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CandidateStageRequest request) {
        return stageService.createStage(principal.organisationId(), request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CandidateStageResponse update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CandidateStageRequest request) {
        return stageService.updateStage(principal.organisationId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        stageService.deleteStage(principal.organisationId(), id);
    }
}
