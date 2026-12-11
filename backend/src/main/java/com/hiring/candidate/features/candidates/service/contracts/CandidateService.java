package com.hiring.candidate.features.candidates.service.contracts;

import com.hiring.candidate.components.security.UserPrincipal;
import com.hiring.candidate.features.candidates.dto.CandidateRequest;
import com.hiring.candidate.features.candidates.dto.CandidateResponse;
import com.hiring.candidate.features.candidates.entity.CandidateStatus;

import java.util.List;

public interface CandidateService {

    CandidateResponse create(UserPrincipal principal, CandidateRequest request);

    List<CandidateResponse> list(
            UserPrincipal principal,
            String query,
            String status,
            String skills,
            Integer minExperience,
            Integer maxExperience,
            String location
    );

    CandidateResponse getById(UserPrincipal principal, Long id);

    CandidateResponse update(UserPrincipal principal, Long id, CandidateRequest request);

    void delete(UserPrincipal principal, Long id);
}
