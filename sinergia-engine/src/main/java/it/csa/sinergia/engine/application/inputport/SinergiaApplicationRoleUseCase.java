package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.SinergiaApplicationRole;
import it.csa.sinergia.engine.domain.model.SinergiaApplicationRoleResponseDTO;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public interface SinergiaApplicationRoleUseCase {

    SinergiaApplicationRole create(SinergiaApplicationRole zoonApplicationRole, String tenantId, String currentUser);

    SinergiaApplicationRole update(SinergiaApplicationRole zoonApplicationRole, String tenantId, String currentUser);

    SinergiaApplicationRole findById(ObjectId zoonApplicationRoleId, String tenantId);

    void deleteById(ObjectId zoonApplicationRoleId, String tenantId, String currentUser);

    Optional<SinergiaApplicationRole> findByName(String roleName, String tenantId);

    Optional<SinergiaApplicationRole> findByNameLastVersion(String roleName, String tenantId);

    List<SinergiaApplicationRoleResponseDTO> findAll(String tenantId);

    SearchResults<SinergiaApplicationRole> search(SearchCriteria searchCriteria, String tenantId);

}

