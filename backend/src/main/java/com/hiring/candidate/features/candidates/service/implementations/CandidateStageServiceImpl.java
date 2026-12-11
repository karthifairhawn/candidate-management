package com.hiring.candidate.features.candidates.service.implementations;

import com.hiring.candidate.components.common.ApiException;
import com.hiring.candidate.features.candidates.dao.CandidateDao;
import com.hiring.candidate.features.candidates.dao.CandidateStageDao;
import com.hiring.candidate.features.candidates.dto.CandidateStageRequest;
import com.hiring.candidate.features.candidates.dto.CandidateStageResponse;
import com.hiring.candidate.features.candidates.entity.CandidateStage;
import com.hiring.candidate.features.candidates.service.contracts.CandidateStageService;
import com.hiring.candidate.features.organisation.entity.Organisation;
import com.hiring.candidate.features.organisation.service.contracts.OrganisationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CandidateStageServiceImpl implements CandidateStageService {

    private final CandidateStageDao stageDao;
    private final CandidateDao candidateDao;
    private final OrganisationService organisationService;

    public CandidateStageServiceImpl(
            CandidateStageDao stageDao,
            CandidateDao candidateDao,
            OrganisationService organisationService) {
        this.stageDao = stageDao;
        this.candidateDao = candidateDao;
        this.organisationService = organisationService;
    }

    @Override
    @Transactional
    public List<CandidateStageResponse> listStages(Long organisationId) {
        List<CandidateStage> stages = ensureDefaultStages(organisationId);
        return stages.stream().map(CandidateStageResponse::from).toList();
    }

    @Override
    @Transactional
    public String getDefaultStageKey(Long organisationId) {
        List<CandidateStage> stages = ensureDefaultStages(organisationId);
        return stages.stream()
                .filter(CandidateStage::isDefault)
                .findFirst()
                .orElse(stages.get(0))
                .getStageKey();
    }

    @Override
    @Transactional
    public CandidateStageResponse createStage(Long organisationId, CandidateStageRequest request) {
        List<CandidateStage> existing = ensureDefaultStages(organisationId);
        Organisation organisation = organisationService.getEntityById(organisationId);

        String baseKey = toStageKey(request.name());
        String key = baseKey;
        int suffix = 2;
        while (stageDao.existsByOrganisationIdAndStageKeyIgnoreCase(organisationId, key)) {
            key = baseKey + "_" + suffix++;
        }

        boolean makeDefault = Boolean.TRUE.equals(request.isDefault());
        if (makeDefault) {
            clearDefaultFlag(existing);
        }

        CandidateStage stage = new CandidateStage();
        stage.setOrganisation(organisation);
        stage.setName(request.name().trim());
        stage.setStageKey(key);
        stage.setColor(request.color() != null ? request.color() : "#6366F1");
        stage.setSortOrder(request.sortOrder() != null ? request.sortOrder() : existing.size());
        stage.setDefault(makeDefault);

        return CandidateStageResponse.from(stageDao.save(stage));
    }

    @Override
    @Transactional
    public CandidateStageResponse updateStage(Long organisationId, Long stageId, CandidateStageRequest request) {
        List<CandidateStage> existing = ensureDefaultStages(organisationId);
        CandidateStage stage = stageDao.findByIdAndOrganisationId(stageId, organisationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stage not found"));

        stage.setName(request.name().trim());
        if (request.color() != null) {
            stage.setColor(request.color());
        }
        if (request.sortOrder() != null) {
            stage.setSortOrder(request.sortOrder());
        }
        if (Boolean.TRUE.equals(request.isDefault())) {
            clearDefaultFlag(existing);
            stage.setDefault(true);
        }

        return CandidateStageResponse.from(stageDao.save(stage));
    }

    @Override
    @Transactional
    public void deleteStage(Long organisationId, Long stageId) {
        List<CandidateStage> existing = ensureDefaultStages(organisationId);
        if (existing.size() <= 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "At least one pipeline stage must remain");
        }

        CandidateStage toDelete = stageDao.findByIdAndOrganisationId(stageId, organisationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stage not found"));

        CandidateStage fallback = existing.stream()
                .filter(s -> !s.getId().equals(stageId))
                .filter(CandidateStage::isDefault)
                .findFirst()
                .orElseGet(() -> existing.stream()
                        .filter(s -> !s.getId().equals(stageId))
                        .findFirst()
                        .orElseThrow());

        if (toDelete.isDefault()) {
            fallback.setDefault(true);
            stageDao.save(fallback);
        }

        candidateDao.reassignStage(organisationId, toDelete.getStageKey(), fallback.getStageKey());
        stageDao.delete(toDelete);
    }

    private List<CandidateStage> ensureDefaultStages(Long organisationId) {
        List<CandidateStage> existing = stageDao.findByOrganisationIdOrderBySortOrderAscIdAsc(organisationId);
        if (!existing.isEmpty()) {
            return existing;
        }

        Organisation organisation = organisationService.getEntityById(organisationId);
        List<CandidateStage> defaults = List.of(
                buildDefaultStage(organisation, "New", "NEW", "#6366F1", 0, true),
                buildDefaultStage(organisation, "Screening", "SCREENING", "#0EA5E9", 1, false),
                buildDefaultStage(organisation, "Interview", "INTERVIEW", "#F59E0B", 2, false),
                buildDefaultStage(organisation, "Offer", "OFFER", "#8B5CF6", 3, false),
                buildDefaultStage(organisation, "Hired", "HIRED", "#10B981", 4, false),
                buildDefaultStage(organisation, "Rejected", "REJECTED", "#EF4444", 5, false)
        );
        return stageDao.saveAll(defaults);
    }

    private CandidateStage buildDefaultStage(
            Organisation org, String name, String key, String color, int order, boolean isDefault) {
        CandidateStage s = new CandidateStage();
        s.setOrganisation(org);
        s.setName(name);
        s.setStageKey(key);
        s.setColor(color);
        s.setSortOrder(order);
        s.setDefault(isDefault);
        return s;
    }

    private void clearDefaultFlag(List<CandidateStage> stages) {
        for (CandidateStage s : stages) {
            if (s.isDefault()) {
                s.setDefault(false);
                stageDao.save(s);
            }
        }
    }

    private String toStageKey(String name) {
        String cleaned = name.trim().toUpperCase().replaceAll("[^A-Z0-9]+", "_").replaceAll("^_|_$", "");
        if (cleaned.isEmpty()) {
            cleaned = "STAGE";
        }
        return cleaned.length() > 50 ? cleaned.substring(0, 50) : cleaned;
    }
}
