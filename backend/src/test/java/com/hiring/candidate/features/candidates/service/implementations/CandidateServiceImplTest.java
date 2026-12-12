package com.hiring.candidate.features.candidates.service.implementations;

import com.hiring.candidate.TestSecuritySupport;
import com.hiring.candidate.components.common.ApiException;
import com.hiring.candidate.components.security.UserPrincipal;
import com.hiring.candidate.features.candidates.dao.CandidateAttachmentDao;
import com.hiring.candidate.features.candidates.dao.CandidateDao;
import com.hiring.candidate.features.candidates.dao.CandidateNoteDao;
import com.hiring.candidate.features.candidates.dto.CandidateRequest;
import com.hiring.candidate.features.candidates.dto.CandidateResponse;
import com.hiring.candidate.features.candidates.dto.CandidateStageResponse;
import com.hiring.candidate.features.candidates.dto.OverviewResponse;
import com.hiring.candidate.features.candidates.entity.Candidate;
import com.hiring.candidate.features.candidates.entity.CandidateNote;
import com.hiring.candidate.features.candidates.service.contracts.CandidateStageService;
import com.hiring.candidate.features.organisation.entity.Organisation;
import com.hiring.candidate.features.organisation.service.contracts.OrganisationService;
import com.hiring.candidate.features.users.dao.UserDao;
import com.hiring.candidate.features.users.entity.Role;
import com.hiring.candidate.features.users.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CandidateServiceImplTest {

    @Mock
    private CandidateDao candidateDao;

    @Mock
    private CandidateNoteDao noteDao;

    @Mock
    private CandidateAttachmentDao attachmentDao;

    @Mock
    private OrganisationService organisationService;

    @Mock
    private CandidateStageService stageService;

    @Mock
    private UserDao userDao;

    @InjectMocks
    private CandidateServiceImpl candidateService;

    private Candidate sampleCandidate(Long id, Long ownerId, String status, String skills) {
        Organisation org = new Organisation();
        ReflectionTestUtils.setField(org, "id", 10L);

        Candidate c = new Candidate();
        ReflectionTestUtils.setField(c, "id", id);
        ReflectionTestUtils.setField(c, "createdAt", Instant.now());
        c.setOrganisation(org);
        c.setOwnerId(ownerId);
        c.setFirstName("Jane");
        c.setLastName("Doe");
        c.setEmail("jane@example.com");
        c.setStatus(status);
        c.setSkills(skills);
        c.setCurrentSalaryAmount(new BigDecimal("150000"));
        c.setCurrentSalaryCurrency("USD");
        c.setDateOfBirth(LocalDate.of(1995, 5, 10));
        c.setGender("Female");
        return c;
    }

    @Test
    void create_throws409_whenDuplicateEmailExists() {
        UserPrincipal admin = TestSecuritySupport.adminPrincipal();
        when(candidateDao.existsDuplicateEmail(10L, "jane@example.com", null)).thenReturn(true);

        CandidateRequest req = new CandidateRequest(
                "Jane", "Doe", "Jane@Example.com", null, "+14155551234", null,
                null, null, null, null, "NEW", null, null, null, null, null, null, null, null, null
        );

        assertThatThrownBy(() -> candidateService.create(admin, req))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void getById_hidesSalaryAndComplianceFields_forNonOwnerMember() {
        UserPrincipal member = TestSecuritySupport.memberPrincipal(); // userId = 2L
        Candidate candidate = sampleCandidate(100L, 1L, "NEW", "Java"); // owned by 1L
        when(candidateDao.findByIdAndOrganisationId(100L, 10L)).thenReturn(Optional.of(candidate));

        CandidateResponse response = candidateService.getById(member, 100L);

        assertThat(response.canViewSalary()).isFalse();
        assertThat(response.currentSalaryAmount()).isNull();
        assertThat(response.dateOfBirth()).isNull();
        assertThat(response.gender()).isNull();
    }

    @Test
    void getById_showsSalaryAndComplianceFields_forAdmin() {
        UserPrincipal admin = TestSecuritySupport.adminPrincipal();
        Candidate candidate = sampleCandidate(100L, 2L, "NEW", "Java");
        when(candidateDao.findByIdAndOrganisationId(100L, 10L)).thenReturn(Optional.of(candidate));

        CandidateResponse response = candidateService.getById(admin, 100L);

        assertThat(response.canViewSalary()).isTrue();
        assertThat(response.currentSalaryAmount()).isEqualByComparingTo("150000");
        assertThat(response.dateOfBirth()).isEqualTo(LocalDate.of(1995, 5, 10));
        assertThat(response.gender()).isEqualTo("Female");
    }

    @Test
    void delete_cleansUpNotesAndAttachments_beforeDeletingCandidate() {
        UserPrincipal admin = TestSecuritySupport.adminPrincipal();
        Candidate candidate = sampleCandidate(100L, 1L, "NEW", "Java");
        when(candidateDao.findByIdAndOrganisationId(100L, 10L)).thenReturn(Optional.of(candidate));

        candidateService.delete(admin, 100L);

        verify(noteDao).deleteByCandidateId(100L);
        verify(attachmentDao).deleteByCandidateId(100L);
        verify(candidateDao).delete(candidate);
    }

    @Test
    void deleteNote_throws403_whenMemberDeletesAnotherRecruitersNote() {
        UserPrincipal member = TestSecuritySupport.memberPrincipal(); // userId = 2L
        Candidate candidate = sampleCandidate(100L, 1L, "NEW", "Java");
        CandidateNote note = new CandidateNote();
        ReflectionTestUtils.setField(note, "id", 50L);
        note.setAuthorId(1L); // authored by user 1

        when(candidateDao.findByIdAndOrganisationId(100L, 10L)).thenReturn(Optional.of(candidate));
        when(noteDao.findByIdAndCandidateId(50L, 100L)).thenReturn(Optional.of(note));

        assertThatThrownBy(() -> candidateService.deleteNote(member, 100L, 50L))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void uploadAttachment_throws400_whenFileIsEmpty() {
        UserPrincipal admin = TestSecuritySupport.adminPrincipal();
        MockMultipartFile emptyFile = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);

        assertThatThrownBy(() -> candidateService.uploadAttachment(admin, 100L, emptyFile, "RESUME"))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void getOverview_computesAccuratePipelineAndSkillMetrics() {
        UserPrincipal admin = TestSecuritySupport.adminPrincipal();
        Candidate c1 = sampleCandidate(1L, 1L, "NEW", "Java, Spring Boot");
        Candidate c2 = sampleCandidate(2L, 1L, "HIRED", "Java, Vue.js");
        Candidate c3 = sampleCandidate(3L, 2L, "REJECTED", "Python");

        User u1 = new User();
        ReflectionTestUtils.setField(u1, "id", 1L);
        u1.setFirstName("Alex");
        u1.setLastName("Morgan");
        u1.setRole(Role.ADMIN);

        when(candidateDao.findByOrganisationIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(c1, c2, c3));
        when(stageService.listStages(10L)).thenReturn(List.of(
                new CandidateStageResponse(1L, "New", "NEW", "#6366F1", 0, true),
                new CandidateStageResponse(2L, "Hired", "HIRED", "#10B981", 1, false)
        ));
        when(userDao.findByOrganisationId(10L)).thenReturn(List.of(u1));
        when(attachmentDao.findCandidateIdsWithResumeByOrganisationId(10L)).thenReturn(Set.of(1L, 2L));
        when(noteDao.countByCandidateOrganisationId(10L)).thenReturn(4L);
        when(noteDao.findTop5ByCandidateOrganisationIdOrderByCreatedAtDesc(10L)).thenReturn(List.of());

        OverviewResponse overview = candidateService.getOverview(admin);

        assertThat(overview.totalCandidates()).isEqualTo(3);
        assertThat(overview.activePipelineCount()).isEqualTo(1);
        assertThat(overview.hiredCount()).isEqualTo(1);
        assertThat(overview.rejectedCount()).isEqualTo(1);
        assertThat(overview.candidatesWithResume()).isEqualTo(2);
        assertThat(overview.topSkills().get(0).skill()).isEqualTo("Java");
        assertThat(overview.topSkills().get(0).count()).isEqualTo(2);
    }
}
