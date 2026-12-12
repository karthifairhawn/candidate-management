package com.hiring.candidate.features.candidates.controller;

import com.hiring.candidate.TestSecuritySupport;
import com.hiring.candidate.components.common.ApiException;
import com.hiring.candidate.components.common.GlobalExceptionHandler;
import com.hiring.candidate.features.candidates.dto.CandidateAttachmentResponse;
import com.hiring.candidate.features.candidates.dto.CandidateNoteResponse;
import com.hiring.candidate.features.candidates.dto.CandidateResponse;
import com.hiring.candidate.features.candidates.dto.OverviewResponse;
import com.hiring.candidate.features.candidates.entity.CandidateAttachment;
import com.hiring.candidate.features.candidates.service.contracts.CandidateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CandidateControllerTest {

    @Mock
    private CandidateService candidateService;

    @InjectMocks
    private CandidateController candidateController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(candidateController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(TestSecuritySupport.principalResolver(TestSecuritySupport.adminPrincipal()))
                .build();
    }

    private CandidateResponse sampleCandidate() {
        return new CandidateResponse(
                100L, "Jane", "Doe", "jane@example.com", null, "+14155551234", null,
                "Senior Engineer", "San Francisco, CA", "Java, Spring Boot", 6, "NEW",
                "Strong profile", null, "Female", "American",
                "https://linkedin.com/in/janedoe", null, null,
                new BigDecimal("150000"), "USD", 1L, true, Instant.now(), Instant.now()
        );
    }

    @Test
    void create_returns201_whenValid() throws Exception {
        when(candidateService.create(any(), any())).thenReturn(sampleCandidate());

        String body = """
                {
                  "firstName": "Jane",
                  "lastName": "Doe",
                  "email": "jane@example.com",
                  "phone": "+14155551234",
                  "currentTitle": "Senior Engineer",
                  "status": "NEW"
                }
                """;

        mockMvc.perform(post("/api/v1/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.email").value("jane@example.com"));
    }

    @Test
    void create_returns400_whenInvalidPhoneOrEmail() throws Exception {
        String body = """
                {
                  "firstName": "Jane",
                  "lastName": "Doe",
                  "email": "bad-email",
                  "phone": "123-not-e164"
                }
                """;

        mockMvc.perform(post("/api/v1/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.phone").exists());
    }

    @Test
    void create_returns409_whenDuplicateEmail() throws Exception {
        when(candidateService.create(any(), any()))
                .thenThrow(new ApiException(HttpStatus.CONFLICT, "A candidate with this email already exists"));

        mockMvc.perform(post("/api/v1/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Jane\",\"lastName\":\"Doe\",\"email\":\"jane@example.com\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void list_returns200_withFilters() throws Exception {
        when(candidateService.list(any(), eq("Jane"), eq("NEW"), eq("Java"), eq(3), eq(10), eq("San Francisco")))
                .thenReturn(List.of(sampleCandidate()));

        mockMvc.perform(get("/api/v1/candidates")
                        .param("q", "Jane")
                        .param("status", "NEW")
                        .param("skills", "Java")
                        .param("minExperience", "3")
                        .param("maxExperience", "10")
                        .param("location", "San Francisco"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].firstName").value("Jane"));
    }

    @Test
    void overview_returns200() throws Exception {
        OverviewResponse overview = new OverviewResponse(
                50, 12, 40, 6, 4, 25, 15, 3,
                List.of(new OverviewResponse.StageMetric("NEW", "New", "#6366F1", 12)),
                List.of(new OverviewResponse.SkillMetric("Java", 20)),
                List.of(),
                List.of(),
                List.of(new OverviewResponse.RecruiterMetric(1L, "Alex Morgan", "ADMIN", 50))
        );
        when(candidateService.getOverview(any())).thenReturn(overview);

        mockMvc.perform(get("/api/v1/candidates/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCandidates").value(50))
                .andExpect(jsonPath("$.stageBreakdown[0].stageKey").value("NEW"))
                .andExpect(jsonPath("$.topSkills[0].skill").value("Java"));
    }

    @Test
    void getById_returns200_and404WhenMissing() throws Exception {
        when(candidateService.getById(any(), eq(100L))).thenReturn(sampleCandidate());
        when(candidateService.getById(any(), eq(999L)))
                .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "Candidate not found"));

        mockMvc.perform(get("/api/v1/candidates/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100));

        mockMvc.perform(get("/api/v1/candidates/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_returns200() throws Exception {
        when(candidateService.update(any(), eq(100L), any())).thenReturn(sampleCandidate());

        mockMvc.perform(put("/api/v1/candidates/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Jane\",\"lastName\":\"Doe\",\"email\":\"jane@example.com\",\"status\":\"INTERVIEW\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void delete_returns204() throws Exception {
        doNothing().when(candidateService).delete(any(), eq(100L));

        mockMvc.perform(delete("/api/v1/candidates/100"))
                .andExpect(status().isNoContent());
    }

    @Test
    void notes_listCreateDelete() throws Exception {
        CandidateNoteResponse note = new CandidateNoteResponse(1L, 1L, "Alex Morgan", "Great interview!", Instant.now());
        when(candidateService.listNotes(any(), eq(100L))).thenReturn(List.of(note));
        when(candidateService.addNote(any(), eq(100L), any())).thenReturn(note);
        doNothing().when(candidateService).deleteNote(any(), eq(100L), eq(1L));

        mockMvc.perform(get("/api/v1/candidates/100/notes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("Great interview!"));

        mockMvc.perform(post("/api/v1/candidates/100/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Great interview!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorName").value("Alex Morgan"));

        mockMvc.perform(post("/api/v1/candidates/100/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/v1/candidates/100/notes/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteNote_returns403_whenForbidden() throws Exception {
        doThrow(new ApiException(HttpStatus.FORBIDDEN, "You can only delete your own notes"))
                .when(candidateService).deleteNote(any(), eq(100L), eq(2L));

        mockMvc.perform(delete("/api/v1/candidates/100/notes/2"))
                .andExpect(status().isForbidden());
    }

    @Test
    void attachments_listUploadDownloadDelete() throws Exception {
        CandidateAttachmentResponse att = new CandidateAttachmentResponse(
                5L, "RESUME", "resume.pdf", "application/pdf", 128L, "Alex Morgan", Instant.now()
        );
        when(candidateService.listAttachments(any(), eq(100L))).thenReturn(List.of(att));
        when(candidateService.uploadAttachment(any(), eq(100L), any(), eq("RESUME"))).thenReturn(att);

        CandidateAttachment entity = new CandidateAttachment();
        entity.setFileName("resume.pdf");
        entity.setContentType("application/pdf");
        entity.setData("PDF-BYTES".getBytes());
        when(candidateService.getAttachmentForDownload(any(), eq(100L), eq(5L))).thenReturn(entity);
        doNothing().when(candidateService).deleteAttachment(any(), eq(100L), eq(5L));

        mockMvc.perform(get("/api/v1/candidates/100/attachments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("RESUME"));

        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", "PDF-BYTES".getBytes());
        mockMvc.perform(multipart("/api/v1/candidates/100/attachments")
                        .file(file)
                        .param("category", "RESUME"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("resume.pdf"));

        mockMvc.perform(get("/api/v1/candidates/100/attachments/5/download"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"resume.pdf\""))
                .andExpect(content().bytes("PDF-BYTES".getBytes()));

        mockMvc.perform(delete("/api/v1/candidates/100/attachments/5"))
                .andExpect(status().isNoContent());
    }
}
