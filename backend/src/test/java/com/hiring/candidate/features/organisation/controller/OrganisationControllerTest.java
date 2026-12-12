package com.hiring.candidate.features.organisation.controller;

import com.hiring.candidate.TestSecuritySupport;
import com.hiring.candidate.components.common.ApiException;
import com.hiring.candidate.components.common.GlobalExceptionHandler;
import com.hiring.candidate.features.organisation.dto.OrganisationResponse;
import com.hiring.candidate.features.organisation.service.contracts.OrganisationService;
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

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class OrganisationControllerTest {

    @Mock
    private OrganisationService organisationService;

    @InjectMocks
    private OrganisationController organisationController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(organisationController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(TestSecuritySupport.principalResolver(TestSecuritySupport.adminPrincipal()))
                .build();
    }

    @Test
    void getMyOrganisation_returns200() throws Exception {
        OrganisationResponse org = new OrganisationResponse(10L, "Acme Talent", "acme.io", "Tech", "Recruiting", Instant.now(), Instant.now());
        when(organisationService.getById(10L)).thenReturn(org);

        mockMvc.perform(get("/api/v1/organisations/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme Talent"))
                .andExpect(jsonPath("$.industry").value("Tech"));
    }

    @Test
    void getMyOrganisation_returns404_whenNotFound() throws Exception {
        when(organisationService.getById(10L))
                .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "Organisation not found"));

        mockMvc.perform(get("/api/v1/organisations/me"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateMyOrganisation_returns200_whenValid() throws Exception {
        OrganisationResponse updated = new OrganisationResponse(10L, "Acme Global", "acmeglobal.io", "Software", "Desc", Instant.now(), Instant.now());
        when(organisationService.update(eq(10L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/v1/organisations/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Acme Global\",\"domain\":\"acmeglobal.io\",\"industry\":\"Software\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme Global"));
    }

    @Test
    void updateMyOrganisation_returns400_whenNameBlank() throws Exception {
        mockMvc.perform(put("/api/v1/organisations/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
    }
}
