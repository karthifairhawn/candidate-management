package com.hiring.candidate.features.organisation.service.implementations;

import com.hiring.candidate.components.common.ApiException;
import com.hiring.candidate.features.organisation.dao.OrganisationDao;
import com.hiring.candidate.features.organisation.dto.OrganisationRequest;
import com.hiring.candidate.features.organisation.dto.OrganisationResponse;
import com.hiring.candidate.features.organisation.entity.Organisation;
import com.hiring.candidate.features.organisation.service.contracts.OrganisationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrganisationServiceImpl implements OrganisationService {

    private final OrganisationDao organisationDao;

    public OrganisationServiceImpl(OrganisationDao organisationDao) {
        this.organisationDao = organisationDao;
    }

    @Override
    @Transactional
    public Organisation createOrganisation(OrganisationRequest request) {
        Organisation org = new Organisation();
        org.setName(request.name().trim());
        org.setDomain(trimToNull(request.domain()));
        org.setIndustry(trimToNull(request.industry()));
        org.setDescription(trimToNull(request.description()));
        return organisationDao.save(org);
    }

    @Override
    @Transactional(readOnly = true)
    public Organisation getEntityById(Long id) {
        return organisationDao.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organisation not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public OrganisationResponse getById(Long id) {
        return OrganisationResponse.from(getEntityById(id));
    }

    @Override
    @Transactional
    public OrganisationResponse update(Long id, OrganisationRequest request) {
        Organisation org = getEntityById(id);
        org.setName(request.name().trim());
        org.setDomain(trimToNull(request.domain()));
        org.setIndustry(trimToNull(request.industry()));
        org.setDescription(trimToNull(request.description()));
        return OrganisationResponse.from(organisationDao.save(org));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
