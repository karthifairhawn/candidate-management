package com.hiring.candidate.features.organisation.controller;

import com.hiring.candidate.components.security.UserPrincipal;
import com.hiring.candidate.features.organisation.dto.OrganisationRequest;
import com.hiring.candidate.features.organisation.dto.OrganisationResponse;
import com.hiring.candidate.features.organisation.service.contracts.OrganisationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/organisations")
public class OrganisationController {

    private final OrganisationService organisationService;

    public OrganisationController(OrganisationService organisationService) {
        this.organisationService = organisationService;
    }

    @GetMapping("/me")
    public OrganisationResponse getMyOrganisation(@AuthenticationPrincipal UserPrincipal principal) {
        return organisationService.getById(principal.organisationId());
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('ADMIN')")
    public OrganisationResponse updateMyOrganisation(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody OrganisationRequest request) {
        return organisationService.update(principal.organisationId(), request);
    }
}
