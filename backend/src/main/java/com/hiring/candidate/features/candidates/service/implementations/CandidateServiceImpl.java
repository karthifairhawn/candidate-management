package com.hiring.candidate.features.candidates.service.implementations;

import com.hiring.candidate.components.common.ApiException;
import com.hiring.candidate.components.security.UserPrincipal;
import com.hiring.candidate.features.candidates.dao.CandidateDao;
import com.hiring.candidate.features.candidates.dao.CandidateSpecifications;
import com.hiring.candidate.features.candidates.dto.CandidateRequest;
import com.hiring.candidate.features.candidates.dto.CandidateResponse;
import com.hiring.candidate.features.candidates.entity.Candidate;
import com.hiring.candidate.features.candidates.service.contracts.CandidateService;
import com.hiring.candidate.features.candidates.service.contracts.CandidateStageService;
import com.hiring.candidate.features.organisation.entity.Organisation;
import com.hiring.candidate.features.organisation.service.contracts.OrganisationService;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CandidateServiceImpl implements CandidateService {

    private final CandidateDao candidateDao;
    private final OrganisationService organisationService;
    private final CandidateStageService stageService;

    public CandidateServiceImpl(
            CandidateDao candidateDao,
            OrganisationService organisationService,
            CandidateStageService stageService) {
        this.candidateDao = candidateDao;
        this.organisationService = organisationService;
        this.stageService = stageService;
    }

    @Override
    @Transactional
    public CandidateResponse create(UserPrincipal principal, CandidateRequest request) {
        Long orgId = principal.organisationId();
        validateDedupe(orgId, request, null);

        Organisation organisation = organisationService.getEntityById(orgId);
        Candidate candidate = new Candidate();
        candidate.setOrganisation(organisation);
        candidate.setOwnerId(principal.userId());

        applyFields(candidate, request, principal, true);
        return CandidateResponse.from(candidateDao.save(candidate), principal);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CandidateResponse> list(
            UserPrincipal principal,
            String query,
            String status,
            String skills,
            Integer minExperience,
            Integer maxExperience,
            String location
    ) {
        var spec = CandidateSpecifications.withFilters(
                principal.organisationId(),
                query,
                status,
                skills,
                minExperience,
                maxExperience,
                location
        );
        return candidateDao.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(c -> CandidateResponse.from(c, principal))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CandidateResponse getById(UserPrincipal principal, Long id) {
        Candidate candidate = getOwnedCandidate(principal.organisationId(), id);
        return CandidateResponse.from(candidate, principal);
    }

    @Override
    @Transactional
    public CandidateResponse update(UserPrincipal principal, Long id, CandidateRequest request) {
        Long orgId = principal.organisationId();
        Candidate candidate = getOwnedCandidate(orgId, id);
        validateDedupe(orgId, request, id);

        applyFields(candidate, request, principal, false);
        return CandidateResponse.from(candidateDao.save(candidate), principal);
    }

    @Override
    @Transactional
    public void delete(UserPrincipal principal, Long id) {
        Candidate candidate = getOwnedCandidate(principal.organisationId(), id);
        candidateDao.delete(candidate);
    }

    private Candidate getOwnedCandidate(Long orgId, Long id) {
        return candidateDao.findByIdAndOrganisationId(id, orgId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Candidate not found"));
    }

    private void validateDedupe(Long orgId, CandidateRequest request, Long excludeId) {
        String primaryEmail = normalizeEmail(request.email());
        String secondaryEmail = normalizeEmail(request.secondaryEmail());
        String primaryPhone = trimToNull(request.phone());
        String secondaryPhone = trimToNull(request.secondaryPhone());

        if (primaryEmail != null && secondaryEmail != null && primaryEmail.equals(secondaryEmail)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Secondary email cannot be the same as primary email");
        }
        if (primaryPhone != null && secondaryPhone != null && primaryPhone.equals(secondaryPhone)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Secondary phone cannot be the same as primary phone");
        }

        if (primaryEmail != null && candidateDao.existsDuplicateEmail(orgId, primaryEmail, excludeId)) {
            throw new ApiException(HttpStatus.CONFLICT, "A candidate with this email already exists in your organisation");
        }
        if (secondaryEmail != null && candidateDao.existsDuplicateEmail(orgId, secondaryEmail, excludeId)) {
            throw new ApiException(HttpStatus.CONFLICT, "A candidate with this secondary email already exists in your organisation");
        }
        if (primaryPhone != null && candidateDao.existsDuplicatePhone(orgId, primaryPhone, excludeId)) {
            throw new ApiException(HttpStatus.CONFLICT, "A candidate with this phone number already exists in your organisation");
        }
        if (secondaryPhone != null && candidateDao.existsDuplicatePhone(orgId, secondaryPhone, excludeId)) {
            throw new ApiException(HttpStatus.CONFLICT, "A candidate with this secondary phone already exists in your organisation");
        }
    }

    private void applyFields(Candidate candidate, CandidateRequest request, UserPrincipal principal, boolean isCreate) {
        boolean isAdmin = "ADMIN".equals(principal.role());
        boolean isOwnerOrAdmin = isAdmin || (candidate.getOwnerId() != null && candidate.getOwnerId().equals(principal.userId()));

        candidate.setFirstName(request.firstName().trim());
        candidate.setLastName(request.lastName().trim());
        candidate.setEmail(normalizeEmail(request.email()));
        candidate.setSecondaryEmail(normalizeEmail(request.secondaryEmail()));
        candidate.setPhone(trimToNull(request.phone()));
        candidate.setSecondaryPhone(trimToNull(request.secondaryPhone()));
        candidate.setCurrentTitle(trimToNull(request.currentTitle()));
        candidate.setLocation(trimToNull(request.location()));
        candidate.setSkills(trimToNull(request.skills()));
        candidate.setExperienceYears(request.experienceYears());
        String requestedStatus = trimToNull(request.status());
        if (requestedStatus != null) {
            candidate.setStatus(requestedStatus);
        } else if (isCreate) {
            candidate.setStatus(stageService.getDefaultStageKey(principal.organisationId()));
        }
        candidate.setNotes(trimToNull(request.notes()));
        candidate.setNationality(trimToNull(request.nationality()));
        candidate.setLinkedinUrl(trimToNull(request.linkedinUrl()));
        candidate.setGithubUrl(trimToNull(request.githubUrl()));
        candidate.setPortfolioUrl(trimToNull(request.portfolioUrl()));

        // Compliance fields: admin-only
        if (isAdmin) {
            candidate.setDateOfBirth(request.dateOfBirth());
            candidate.setGender(trimToNull(request.gender()));
        }

        // Current salary: owner recruiter and admin only
        if (isOwnerOrAdmin) {
            candidate.setCurrentSalaryAmount(request.currentSalaryAmount());
            String currency = trimToNull(request.currentSalaryCurrency());
            candidate.setCurrentSalaryCurrency(
                    request.currentSalaryAmount() != null ? (currency != null ? currency.toUpperCase() : "USD") : null
            );
        }
    }

    private String normalizeEmail(String value) {
        String trimmed = trimToNull(value);
        return trimmed != null ? trimmed.toLowerCase() : null;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
