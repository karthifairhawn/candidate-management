package com.hiring.candidate.features.candidates.service.implementations;

import com.hiring.candidate.components.common.ApiException;
import com.hiring.candidate.components.security.UserPrincipal;
import com.hiring.candidate.features.candidates.dao.CandidateAttachmentDao;
import com.hiring.candidate.features.candidates.dao.CandidateDao;
import com.hiring.candidate.features.candidates.dao.CandidateNoteDao;
import com.hiring.candidate.features.candidates.dao.CandidateSpecifications;
import com.hiring.candidate.features.candidates.dto.CandidateAttachmentResponse;
import com.hiring.candidate.features.candidates.dto.CandidateNoteRequest;
import com.hiring.candidate.features.candidates.dto.CandidateNoteResponse;
import com.hiring.candidate.features.candidates.dto.CandidateRequest;
import com.hiring.candidate.features.candidates.dto.CandidateResponse;
import com.hiring.candidate.features.candidates.dto.CandidateStageResponse;
import com.hiring.candidate.features.candidates.dto.OverviewResponse;
import com.hiring.candidate.features.candidates.entity.Candidate;
import com.hiring.candidate.features.candidates.entity.CandidateAttachment;
import com.hiring.candidate.features.candidates.entity.CandidateNote;
import com.hiring.candidate.features.candidates.service.contracts.CandidateService;
import com.hiring.candidate.features.candidates.service.contracts.CandidateStageService;
import com.hiring.candidate.features.organisation.entity.Organisation;
import com.hiring.candidate.features.organisation.service.contracts.OrganisationService;
import com.hiring.candidate.features.users.dao.UserDao;
import com.hiring.candidate.features.users.entity.User;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CandidateServiceImpl implements CandidateService {

    private final CandidateDao candidateDao;
    private final CandidateNoteDao noteDao;
    private final CandidateAttachmentDao attachmentDao;
    private final OrganisationService organisationService;
    private final CandidateStageService stageService;
    private final UserDao userDao;

    public CandidateServiceImpl(
            CandidateDao candidateDao,
            CandidateNoteDao noteDao,
            CandidateAttachmentDao attachmentDao,
            OrganisationService organisationService,
            CandidateStageService stageService,
            UserDao userDao) {
        this.candidateDao = candidateDao;
        this.noteDao = noteDao;
        this.attachmentDao = attachmentDao;
        this.organisationService = organisationService;
        this.stageService = stageService;
        this.userDao = userDao;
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
        noteDao.deleteByCandidateId(candidate.getId());
        attachmentDao.deleteByCandidateId(candidate.getId());
        candidateDao.delete(candidate);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CandidateNoteResponse> listNotes(UserPrincipal principal, Long candidateId) {
        getOwnedCandidate(principal.organisationId(), candidateId);
        return noteDao.findByCandidateIdOrderByCreatedAtDesc(candidateId)
                .stream()
                .map(CandidateNoteResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public CandidateNoteResponse addNote(UserPrincipal principal, Long candidateId, CandidateNoteRequest request) {
        Candidate candidate = getOwnedCandidate(principal.organisationId(), candidateId);
        CandidateNote note = new CandidateNote();
        note.setCandidate(candidate);
        note.setAuthorId(principal.userId());
        note.setAuthorName(resolveUserDisplayName(principal));
        note.setContent(request.content().trim());
        return CandidateNoteResponse.from(noteDao.save(note));
    }

    @Override
    @Transactional
    public void deleteNote(UserPrincipal principal, Long candidateId, Long noteId) {
        getOwnedCandidate(principal.organisationId(), candidateId);
        CandidateNote note = noteDao.findByIdAndCandidateId(noteId, candidateId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Note not found"));
        boolean isAdmin = "ADMIN".equals(principal.role());
        if (!isAdmin && !note.getAuthorId().equals(principal.userId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only delete your own notes");
        }
        noteDao.delete(note);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CandidateAttachmentResponse> listAttachments(UserPrincipal principal, Long candidateId) {
        getOwnedCandidate(principal.organisationId(), candidateId);
        return attachmentDao.findByCandidateIdOrderByUploadedAtDesc(candidateId)
                .stream()
                .map(CandidateAttachmentResponse::from)
                .toList();
    }

    private static final Path UPLOAD_ROOT = Paths.get("uploads", "candidates").toAbsolutePath().normalize();

    @Override
    @Transactional
    public CandidateAttachmentResponse uploadAttachment(
            UserPrincipal principal,
            Long candidateId,
            MultipartFile file,
            String category) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please select a file to upload");
        }
        Candidate candidate = getOwnedCandidate(principal.organisationId(), candidateId);
        String normalizedCategory = "RESUME".equalsIgnoreCase(category) ? "RESUME" : "OTHER";

        String originalName = file.getOriginalFilename();
        String safeName = (originalName == null || originalName.isBlank()) ? "attachment" : originalName.trim();
        String contentType = (file.getContentType() == null || file.getContentType().isBlank())
                ? "application/octet-stream"
                : file.getContentType();

        String storedFileName = UUID.randomUUID() + "_" + safeName.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path candidateDir = UPLOAD_ROOT.resolve(String.valueOf(candidateId));
        Path targetPath = candidateDir.resolve(storedFileName);

        try {
            Files.createDirectories(candidateDir);
            file.transferTo(targetPath);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store uploaded file");
        }

        CandidateAttachment attachment = new CandidateAttachment();
        attachment.setCandidate(candidate);
        attachment.setCategory(normalizedCategory);
        attachment.setFileName(safeName);
        attachment.setContentType(contentType);
        attachment.setFileSize(file.getSize());
        attachment.setUploadedById(principal.userId());
        attachment.setUploadedByName(resolveUserDisplayName(principal));
        attachment.setStoragePath(targetPath.toString());
        attachment.setData(new byte[0]);

        return CandidateAttachmentResponse.from(attachmentDao.save(attachment));
    }

    @Override
    @Transactional(readOnly = true)
    public CandidateAttachment getAttachmentForDownload(UserPrincipal principal, Long candidateId, Long attachmentId) {
        getOwnedCandidate(principal.organisationId(), candidateId);
        CandidateAttachment attachment = attachmentDao.findByIdAndCandidateId(attachmentId, candidateId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Attachment not found"));

        if (attachment.getStoragePath() != null && !attachment.getStoragePath().isBlank()) {
            Path path = Paths.get(attachment.getStoragePath());
            if (!Files.exists(path)) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Attachment file not found on disk");
            }
            try {
                attachment.setData(Files.readAllBytes(path));
            } catch (IOException ex) {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read attachment file");
            }
        } else {
            attachment.getData();
        }
        return attachment;
    }

    @Override
    @Transactional
    public void deleteAttachment(UserPrincipal principal, Long candidateId, Long attachmentId) {
        getOwnedCandidate(principal.organisationId(), candidateId);
        CandidateAttachment attachment = attachmentDao.findByIdAndCandidateId(attachmentId, candidateId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Attachment not found"));
        if (attachment.getStoragePath() != null && !attachment.getStoragePath().isBlank()) {
            try {
                Files.deleteIfExists(Paths.get(attachment.getStoragePath()));
            } catch (IOException ignored) {
            }
        }
        attachmentDao.delete(attachment);
    }

    private String resolveUserDisplayName(UserPrincipal principal) {
        return userDao.findById(principal.userId())
                .map(u -> (u.getFirstName() + " " + u.getLastName()).trim())
                .orElse(principal.email());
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

        if (isAdmin) {
            candidate.setDateOfBirth(request.dateOfBirth());
            candidate.setGender(trimToNull(request.gender()));
        }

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

    @Override
    @Transactional(readOnly = true)
    public OverviewResponse getOverview(UserPrincipal principal) {
        Long orgId = principal.organisationId();
        List<Candidate> candidates = candidateDao.findByOrganisationIdOrderByCreatedAtDesc(orgId);
        List<CandidateStageResponse> stages = stageService.listStages(orgId);
        List<User> team = userDao.findByOrganisationId(orgId);
        Set<Long> candidateIdsWithResume = attachmentDao.findCandidateIdsWithResumeByOrganisationId(orgId);
        long totalNotes = noteDao.countByCandidateOrganisationId(orgId);
        List<CandidateNote> recentNoteEntities = noteDao.findTop5ByCandidateOrganisationIdOrderByCreatedAtDesc(orgId);

        Instant sevenDaysAgo = Instant.now().minus(7, ChronoUnit.DAYS);
        long totalCandidates = candidates.size();
        long addedThisWeek = candidates.stream()
                .filter(c -> c.getCreatedAt() != null && c.getCreatedAt().isAfter(sevenDaysAgo))
                .count();

        Map<String, Long> countsByStage = candidates.stream()
                .collect(Collectors.groupingBy(
                        c -> c.getStatus() != null ? c.getStatus().toUpperCase() : "NEW",
                        Collectors.counting()
                ));

        long hiredCount = countsByStage.getOrDefault("HIRED", 0L);
        long rejectedCount = countsByStage.getOrDefault("REJECTED", 0L);
        long activePipelineCount = Math.max(0L, totalCandidates - hiredCount - rejectedCount);

        List<OverviewResponse.StageMetric> stageBreakdown = stages.stream()
                .map(st -> new OverviewResponse.StageMetric(
                        st.stageKey(),
                        st.name(),
                        st.color(),
                        countsByStage.getOrDefault(st.stageKey().toUpperCase(), 0L)
                ))
                .toList();

        // Top 8 skills across the organisation's candidates
        Map<String, Long> skillCounts = new LinkedHashMap<>();
        Map<String, String> skillDisplay = new LinkedHashMap<>();
        for (Candidate c : candidates) {
            if (c.getSkills() == null || c.getSkills().isBlank()) continue;
            for (String raw : c.getSkills().split(",")) {
                String trimmed = raw.trim();
                if (trimmed.isEmpty()) continue;
                String key = trimmed.toLowerCase();
                skillDisplay.putIfAbsent(key, trimmed);
                skillCounts.merge(key, 1L, Long::sum);
            }
        }
        List<OverviewResponse.SkillMetric> topSkills = skillCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(8)
                .map(e -> new OverviewResponse.SkillMetric(skillDisplay.get(e.getKey()), e.getValue()))
                .toList();

        // Latest 5 candidates
        List<OverviewResponse.RecentCandidateItem> recentCandidates = candidates.stream()
                .limit(5)
                .map(c -> new OverviewResponse.RecentCandidateItem(
                        c.getId(),
                        c.getFirstName(),
                        c.getLastName(),
                        c.getCurrentTitle(),
                        c.getLocation(),
                        c.getStatus(),
                        candidateIdsWithResume.contains(c.getId()),
                        c.getCreatedAt()
                ))
                .toList();

        // Latest 5 recruiter notes
        List<OverviewResponse.RecentNoteItem> recentNotes = recentNoteEntities.stream()
                .map(n -> new OverviewResponse.RecentNoteItem(
                        n.getId(),
                        n.getCandidate().getId(),
                        n.getCandidate().getFirstName() + " " + n.getCandidate().getLastName(),
                        n.getAuthorName(),
                        n.getContent(),
                        n.getCreatedAt()
                ))
                .toList();

        // Candidates owned per recruiter
        Map<Long, Long> countsByOwner = candidates.stream()
                .filter(c -> c.getOwnerId() != null)
                .collect(Collectors.groupingBy(Candidate::getOwnerId, Collectors.counting()));

        List<OverviewResponse.RecruiterMetric> recruiterWorkload = team.stream()
                .map(u -> new OverviewResponse.RecruiterMetric(
                        u.getId(),
                        u.getFirstName() + " " + u.getLastName(),
                        u.getRole().name(),
                        countsByOwner.getOrDefault(u.getId(), 0L)
                ))
                .sorted(Comparator.comparingLong(OverviewResponse.RecruiterMetric::candidateCount).reversed())
                .toList();

        return new OverviewResponse(
                totalCandidates,
                addedThisWeek,
                activePipelineCount,
                hiredCount,
                rejectedCount,
                candidateIdsWithResume.size(),
                totalNotes,
                team.size(),
                stageBreakdown,
                topSkills,
                recentCandidates,
                recentNotes,
                recruiterWorkload
        );
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
