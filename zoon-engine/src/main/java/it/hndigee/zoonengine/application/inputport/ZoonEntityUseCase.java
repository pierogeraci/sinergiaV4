package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.domain.model.search.SearchCriteria;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonEntityResponseDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.response.admin.ComponentDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;

import java.util.List;

public interface ZoonEntityUseCase {

    ZoonEntity create(ZoonEntity zoonEntity, String tenantId, String currentUser);

    ZoonEntity update(ZoonEntity zoonEntity, String tenantId, String currentUser);

    ZoonEntity simpleUpdate(ZoonEntity zoonEntity, String tenantId, String currentUser);

    ZoonEntity findById(ObjectId id, String tenantId);

    ZoonEntity findByLayoutName(String layoutName, String tenantId);
    ZoonEntity findByPolicyNameAndEntity(String entityId,String policyName, String tenantId);

    ZoonEntity findByIdNotDeleted(ObjectId id, String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    ZoonEntity findByNameAndVersion(String name, int version, String tenantId);

    ZoonEntity findByNameLastVersion(String name, String tenantId);

    ZoonEntity findByNameLastVersionAnyStatus(String name, String tenantId);

    List<ZoonEntityResponseDTO> findAll(String tenantId);

    List<ZoonEntityResponseDTO> findAllByStatus(int[] status, String tenantId);

    List<ZoonEntity> findAllZoonEntityModel(String tenantId);

    SearchResults<ZoonEntity> search(SearchCriteria searchCriteria, String tenantId);

    String getEntityNameById(ObjectId id, String tenantId);

    List<ComponentDTO> getComponentsByEntityId(ObjectId id, String tenantId);

    List<ZoonEntityResponseDTO> getContents(String tenantId);

    List<ComponentDTO> getComponentsMultipleByEntityId(ObjectId id, String tenantId);

    ZoonEntity updateStatus(ObjectId id, Integer status, String tenantId, String currentUser);
}
