package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityResponseDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.ComponentDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;

import java.util.List;

public interface SinergiaEntityUseCase {

    SinergiaEntity create(SinergiaEntity sinergiaEntity, String tenantId, String currentUser);

    SinergiaEntity update(SinergiaEntity sinergiaEntity, String tenantId, String currentUser);

    SinergiaEntity simpleUpdate(SinergiaEntity sinergiaEntity, String tenantId, String currentUser);

    SinergiaEntity findById(ObjectId id, String tenantId);

    SinergiaEntity findByLayoutName(String layoutName, String tenantId);
    SinergiaEntity findByPolicyNameAndEntity(String entityId,String policyName, String tenantId);

    SinergiaEntity findByIdNotDeleted(ObjectId id, String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    SinergiaEntity findByNameAndVersion(String name, int version, String tenantId);

    SinergiaEntity findByNameLastVersion(String name, String tenantId);

    SinergiaEntity findByNameLastVersionAnyStatus(String name, String tenantId);

    /**
     * Identità (nome e chiave persistita) della policy con l'id indicato in una qualunque versione,
     * anche chiusa, dell'entità con quel nome nel tenant. Vuoto se assente o ambigua.
     */
    java.util.Optional<it.csa.sinergia.engine.domain.model.PolicyIdentity> findHistoricalPolicyIdentity(
            String entityName, ObjectId policyId, String tenantId);

    List<SinergiaEntityResponseDTO> findAll(String tenantId);

    List<SinergiaEntityResponseDTO> findAllByStatus(int[] status, String tenantId);

    List<SinergiaEntity> findAllSinergiaEntityModel(String tenantId);

    /**
     * Stesse entità correnti di {@link #findAllSinergiaEntityModel}, ma solo con i dati usati dalla
     * navigazione a cartelle (nome, cartella, sistema): una lettura con proiezione, senza caricare
     * le definizioni complete.
     */
    List<it.csa.sinergia.engine.domain.model.EntityHierarchyInfo> findHierarchyEntityInfo(String tenantId);

    SearchResults<SinergiaEntity> search(SearchCriteria searchCriteria, String tenantId);

    String getEntityNameById(ObjectId id, String tenantId);

    List<ComponentDTO> getComponentsByEntityId(ObjectId id, String tenantId);

    List<SinergiaEntityResponseDTO> getContents(String tenantId);

    List<ComponentDTO> getComponentsMultipleByEntityId(ObjectId id, String tenantId);

    SinergiaEntity updateStatus(ObjectId id, Integer status, String tenantId, String currentUser);
}
