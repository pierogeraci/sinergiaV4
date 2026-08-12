package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.ZoonApplicationRole;
import it.hndigee.zoonengine.domain.model.ZoonApplicationRoleResponseDTO;
import it.hndigee.zoonengine.domain.model.search.SearchCriteria;
import it.hndigee.zoonengine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public interface ZoonApplicationRoleUseCase {

    ZoonApplicationRole create(ZoonApplicationRole zoonApplicationRole, String tenantId, String currentUser);

    ZoonApplicationRole update(ZoonApplicationRole zoonApplicationRole, String tenantId, String currentUser);

    ZoonApplicationRole findById(ObjectId zoonApplicationRoleId, String tenantId);

    void deleteById(ObjectId zoonApplicationRoleId, String tenantId, String currentUser);

    Optional<ZoonApplicationRole> findByName(String roleName, String tenantId);

    Optional<ZoonApplicationRole> findByNameLastVersion(String roleName, String tenantId);

    List<ZoonApplicationRoleResponseDTO> findAll(String tenantId);

    SearchResults<ZoonApplicationRole> search(SearchCriteria searchCriteria, String tenantId);

}

