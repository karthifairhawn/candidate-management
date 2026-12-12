package com.hiring.candidate.features.candidates.controller;

import com.hiring.candidate.TestSecuritySupport;
import com.hiring.candidate.components.common.ApiException;
import com.hiring.candidate.components.common.GlobalExceptionHandler;
import com.hiring.candidate.features.candidates.dto.CandidateStageResponse;
import com.hiring.candidate.features.candidates.service.contracts.CandidateStageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CandidateStageControllerTest {

    @Mock
    private CandidateStageService stageService;

    @InjectMocks
    private CandidateStageController stageController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(stageController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(TestSecuritySupport.principalResolver(TestSecuritySupport.adminPrincipal()))
                .build();
    }

    @Test
    void list_returns200() throws Exception {
        CandidateStageResponse s1 = new CandidateStageResponse(1L, "New", "NEW", "#6366F1", 0, true);
        CandidateStageResponse s2 = new CandidateStageResponse(2L, "Interview", "INTERVIEW", "#10B981", 1, false);
        when(stageService.listStages(10L)).thenReturn(List.of(s1, s2));

        mockMvc.perform(get("/api/v1/candidate-stages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].stageKey").value("NEW"));
    }

    @Test
    void create_returns201_whenValid() throws Exception {
        CandidateStageResponse created = new CandidateStageResponse(3L, "Tech Screen", "TECH_SCREEN", "#0EA5E9", 2, false);
        when(stageService.createStage(eq(10L), any())).thenReturn(created);

        mockMvc.perform(post("/api/v1/candidate-stages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Tech Screen\",\"color\":\"#0EA5E9\",\"sortOrder\":2,\"isDefault\":false}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stageKey").value("TECH_SCREEN"));
    }

    @Test
    void create_returns400_whenNameBlank() throws Exception {
        mockMvc.perform(post("/api/v1/candidate-stages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"color\":\"#0EA5E9\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void update_returns200_whenValid() throws Exception {
        CandidateStageResponse updated = new CandidateStageResponse(2L, "Final Interview", "INTERVIEW", "#8B5CF6", 2, false);
        when(stageService.updateStage(eq(10L), eq(2L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/v1/candidate-stages/2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Final Interview\",\"color\":\"#8B5CF6\",\"sortOrder\":2,\"isDefault\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Final Interview"));
    }

    @Test
    void delete_returns204_whenValid() throws Exception {
        doNothing().when(stageService).deleteStage(10L, 2L);

        mockMvc.perform(delete("/api/v1/candidate-stages/2"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_returns400_whenCannotDeleteLastStage() throws Exception {
        doThrow(new ApiException(HttpStatus.BAD_REQUEST, "At least one pipeline stage is required"))
                .when(stageService).deleteStage(10L, 1L);

        mockMvc.perform(delete("/api/v1/candidate-stages/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("At least one pipeline stage is required"));
    }
}
