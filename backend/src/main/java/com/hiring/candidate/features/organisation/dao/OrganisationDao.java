package com.hiring.candidate.features.organisation.dao;

import com.hiring.candidate.features.organisation.entity.Organisation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganisationDao extends JpaRepository<Organisation, Long> {
}
