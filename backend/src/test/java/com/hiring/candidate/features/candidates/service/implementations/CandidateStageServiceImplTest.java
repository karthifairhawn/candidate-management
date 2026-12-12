package com.hiring.candidate.features.candidates.service.implementations;

import com.hiring.candidate.components.common.ApiException;
import com.hiring.candidate.features.candidates.dao.CandidateDao;
import com.hiring.candidate.features.candidates.dao.CandidateStageDao;
import com.hiring.candidate.features.candidates.dto.CandidateStageRequest;
import com.hiring.candidate.features.candidates.dto.CandidateStageResponse;
import com.hiring.candidate.features.candidates.entity.CandidateStage;
import com.hiring.candidate.features.organisation.entity.Organisation;
import com.hiring.candidate.features.organisation.service.contracts.OrganisationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CandidateStageServiceImplTest {

    @Mock
    private CandidateStageDao stageDao;

    @Mock
    private CandidateDao candidateDao;

    @Mock
    private OrganisationService organisationService;

    @InjectMocks
    private CandidateStageServiceImpl stageService;

    private CandidateStage stage(Long id, String name, String key, boolean isDefault) {
        CandidateStage s = new CandidateStage();
        ReflectionTestUtils.setField(s, "id", id);
        s.setName(name);
        s.setStageKey(key);
        s.setColor("#6366F1");
        s.setDefault(isDefault);
        return s;
    }

    @Test
    void createStage_generatesUniqueNormalizedStageKey() {
        Organisation org = new Organisation();
        ReflectionTestUtils.setField(org, "id", 10L);
        CandidateStage existing = stage(1L, "New", "NEW", true);

        when(stageDao.findByOrganisationIdOrderBySortOrderAscIdAsc(10L)).thenReturn(List.of(existing));
        when(organisationService.getEntityById(10L)).thenReturn(org);
        when(stageDao.existsByOrganisationIdAndStageKeyIgnoreCase(10L, "TECH_SCREEN")).thenReturn(false);
        when(stageDao.save(any(CandidateStage.class))).thenAnswer(inv -> {
            CandidateStage s = inv.getArgument(0);
            ReflectionTestUtils.setField(s, "id", 2L);
            return s;
        });

        CandidateStageResponse res = stageService.createStage(
                10L, new CandidateStageRequest("Tech Screen", "#0EA5E9", 1, false)
        );

        assertThat(res.stageKey()).isEqualTo("TECH_SCREEN");
        assertThat(res.name()).isEqualTo("Tech Screen");
    }

    @Test
    void deleteStage_throws400_whenOnlyOneStageRemains() {
        CandidateStage only = stage(1L, "New", "NEW", true);
        when(stageDao.findByOrganisationIdOrderBySortOrderAscIdAsc(10L)).thenReturn(List.of(only));

        assertThatThrownBy(() -> stageService.deleteStage(10L, 1L))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void deleteStage_reassignsCandidatesToFallbackStage() {
        CandidateStage def = stage(1L, "New", "NEW", true);
        CandidateStage interview = stage(2L, "Interview", "INTERVIEW", false);

        when(stageDao.findByOrganisationIdOrderBySortOrderAscIdAsc(10L)).thenReturn(List.of(def, interview));
        when(stageDao.findByIdAndOrganisationId(2L, 10L)).thenReturn(Optional.of(interview));

        stageService.deleteStage(10L, 2L);

        verify(candidateDao).reassignStage(10L, "INTERVIEW", "NEW");
        verify(stageDao).delete(interview);
    }
}
