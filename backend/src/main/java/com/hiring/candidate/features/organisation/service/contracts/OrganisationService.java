package com.hiring.candidate.features.organisation.service.contracts;

import com.hiring.candidate.features.organisation.dto.OrganisationRequest;
import com.hiring.candidate.features.organisation.dto.OrganisationResponse;
import com.hiring.candidate.features.organisation.entity.Organisation;

public interface OrganisationService {

    Organisation createOrganisation(OrganisationRequest request);

    Organisation getEntityById(Long id);

    OrganisationResponse getById(Long id);

    OrganisationResponse update(Long id, OrganisationRequest request);
}
