package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class SinergiaEntityMapper implements InputObj2DomainObjMapper<SinergiaEntityDTO, SinergiaEntity> {

    private final SinergiaPropertyMapper zoonPropertyMapper;
    private final SinergiaStructuredPropertyMapper zoonStructuredPropertyMapper;
    private final SinergiaJobMapper zoonJobMapper;
    private final SinergiaActionMapper zoonActionMapper;
    private final SinergiaPermissionMapper zoonPermissionMapper;
    private final SinergiaContentMapper zoonContentMapper;
    private final SinergiaWorkflowMapper zoonWorkflowMapper;
    private final SinergiaPolicyMapper zoonPolicyMapper;
    private final SinergiaLayoutMapper zoonLayoutMapper;

    public SinergiaEntityMapper(SinergiaPropertyMapper zoonPropertyMapper, SinergiaStructuredPropertyMapper zoonStructuredPropertyMapper, SinergiaJobMapper zoonJobMapper, SinergiaActionMapper zoonActionMapper, SinergiaPermissionMapper zoonPermissionMapper, SinergiaContentMapper zoonContentMapper, SinergiaWorkflowMapper zoonWorkflowMapper, SinergiaPolicyMapper zoonPolicyMapper, SinergiaLayoutMapper zoonLayoutMapper) {
        this.zoonPropertyMapper = zoonPropertyMapper;
        this.zoonStructuredPropertyMapper = zoonStructuredPropertyMapper;
        this.zoonJobMapper = zoonJobMapper;
        this.zoonActionMapper = zoonActionMapper;
        this.zoonPermissionMapper = zoonPermissionMapper;
        this.zoonContentMapper = zoonContentMapper;
        this.zoonWorkflowMapper = zoonWorkflowMapper;
        this.zoonPolicyMapper = zoonPolicyMapper;
        this.zoonLayoutMapper = zoonLayoutMapper;
    }

    @Override
    public SinergiaEntity inputRequestObj2DomainObj(SinergiaEntityDTO inputRequest) {

        SinergiaEntity zoonEntity = new SinergiaEntity();
        zoonEntity.setId(stringToObjectId(inputRequest.getId()));
        zoonEntity.setEntityName(inputRequest.getEntityName());
        zoonEntity.setParentId(stringToObjectId(inputRequest.getParentId()));
        zoonEntity.setCustom(inputRequest.isCustom());
        zoonEntity.setLabelSingle(new Multilingual(inputRequest.getLabelSingleIT(), inputRequest.getLabelSingleEN()));
        zoonEntity.setLabelMulti(new Multilingual(inputRequest.getLabelMultiIT(), inputRequest.getLabelMultiEN()));
        zoonEntity.setIcon(inputRequest.getIcon());
        zoonEntity.setColor(inputRequest.getColor());
        zoonEntity.setSearchable(inputRequest.isSearchable());
        zoonEntity.setCreatable(inputRequest.isCreatable());
        zoonEntity.setValidationRuleId(stringToObjectId(inputRequest.getValidationRuleId()));
        zoonEntity.setSecurityRuleId(stringToObjectId(inputRequest.getSecurityRuleId()));
        zoonEntity.setTitleRuleId(stringToObjectId(inputRequest.getTitleRuleId()));
        zoonEntity.setJsScript(inputRequest.getJsScript());
        if (inputRequest.getTemplateHtml() != null) {
            zoonEntity.setTemplateHtml(SinergiaEntity.ZoonEntityTemplate.valueOf(inputRequest.getTemplateHtml().toUpperCase()));
        }
        zoonEntity.setDefaultLayoutId(stringToObjectId(inputRequest.getDefaultLayoutId()));
        zoonEntity.setDefaultWorkflowId(stringToObjectId(inputRequest.getDefaultWorkflowId()));
        if (inputRequest.getProperties() != null) {
            zoonEntity.setProperties(
                    new java.util.ArrayList<>(inputRequest.getProperties().stream()
                            .map(zoonPropertyMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            zoonEntity.setProperties(new java.util.ArrayList<>());
        }
        if (inputRequest.getStructuredProperties() != null) {
            zoonEntity.setStructuredProperties(
                    new java.util.ArrayList<>(inputRequest.getStructuredProperties().stream()
                            .map(zoonStructuredPropertyMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            zoonEntity.setStructuredProperties(new java.util.ArrayList<>());
        }
        if (inputRequest.getJobs() != null) {
            zoonEntity.setJobs(
                    new java.util.ArrayList<>(inputRequest.getJobs().stream()
                            .map(zoonJobMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            zoonEntity.setJobs(new java.util.ArrayList<>());
        }
        if (inputRequest.getActions() != null) {
            zoonEntity.setActions(
                    new java.util.ArrayList<>(inputRequest.getActions().stream()
                            .map(zoonActionMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            zoonEntity.setActions(new java.util.ArrayList<>());
        }
        if (inputRequest.getPermissions() != null) {
            zoonEntity.setPermissions(
                    new java.util.ArrayList<>(inputRequest.getPermissions().stream()
                            .map(zoonPermissionMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            zoonEntity.setPermissions(new java.util.ArrayList<>());
        }
        if (inputRequest.getContents() != null) {
            zoonEntity.setContents(
                    new java.util.ArrayList<>(inputRequest.getContents().stream()
                            .map(zoonContentMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            zoonEntity.setContents(new java.util.ArrayList<>());
        }
        if (inputRequest.getWorkflows() != null) {
            zoonEntity.setWorkflows(
                    new java.util.ArrayList<>(inputRequest.getWorkflows().stream()
                            .map(zoonWorkflowMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            zoonEntity.setWorkflows(new java.util.ArrayList<>());
        }
        if (inputRequest.getPolicies() != null) {
            zoonEntity.setPolicies(
                    new java.util.ArrayList<>(inputRequest.getPolicies().stream()
                            .map(zoonPolicyMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            zoonEntity.setPolicies(new java.util.ArrayList<>());
        }
        if (inputRequest.getLayouts() != null) {
            zoonEntity.setLayouts(
                    new java.util.ArrayList<>(inputRequest.getLayouts().stream()
                            .map(zoonLayoutMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            zoonEntity.setLayouts(new java.util.ArrayList<>());
        }
        zoonEntity.setTasks(inputRequest.getTasks());
        zoonEntity.setZoonEntity(inputRequest.isZoonEntity());
        zoonEntity.setZoonNote(inputRequest.isZoonNote());
        zoonEntity.setZoonAttachment(inputRequest.isZoonAttachment());
        zoonEntity.setZoonTag(inputRequest.isZoonTag());
        zoonEntity.setZoonDoc(inputRequest.isZoonDoc());
        zoonEntity.setZoonFolder(inputRequest.isZoonFolder());
        // Null passa così com'è: il servizio distingue "non inviato" (valore persistito da
        // conservare in aggiornamento) da un false esplicito, che nasconde il tab.
        zoonEntity.setShowInClientCatalog(inputRequest.getShowInClientCatalog());
        zoonEntity.setSystemEntity(inputRequest.isSystemEntity());
        zoonEntity.setStatus(
                SinergiaEntity.ZoonEntityStatus.fromValue(
                        inputRequest.getDeliveryStatus() != null ? inputRequest.getDeliveryStatus() : 1
                )
        );
        zoonEntity.setModificationDate(inputRequest.getModificationDate());
        zoonEntity.setCreationDate(inputRequest.getCreationDate());
        zoonEntity.setModificationUser(inputRequest.getModificationUser());
        zoonEntity.setCreationUser(inputRequest.getCreationUser());


        return zoonEntity;
    }

    @Override
    public SinergiaEntityDTO domainObj2InputRequestObj(SinergiaEntity domainObject) {

        SinergiaEntityDTO dto = new SinergiaEntityDTO();
        dto.setId(domainObject.getId().toHexString());
        dto.setEntityName(domainObject.getEntityName());
        dto.setParentId(objectIdToString(domainObject.getParentId()));
        dto.setCustom(domainObject.isCustom());
        dto.setLabelSingleIT(domainObject.getLabelSingle().getIt());
        dto.setLabelSingleEN(domainObject.getLabelSingle().getEn());
        dto.setLabelMultiIT(domainObject.getLabelMulti().getIt());
        dto.setLabelMultiEN(domainObject.getLabelMulti().getEn());
        dto.setIcon(domainObject.getIcon());
        dto.setColor(domainObject.getColor());
        dto.setSearchable(domainObject.isSearchable());
        dto.setCreatable(domainObject.isCreatable());
        dto.setValidationRuleId(objectIdToString(domainObject.getValidationRuleId()));
        dto.setSecurityRuleId(objectIdToString(domainObject.getSecurityRuleId()));
        dto.setTitleRuleId(objectIdToString(domainObject.getTitleRuleId()));
        if (domainObject.getTemplateHtml() != null) {
            dto.setTemplateHtml(domainObject.getTemplateHtml().name().toLowerCase());
        }
        dto.setJsScript(domainObject.getJsScript());
        dto.setDefaultLayoutId(objectIdToString(domainObject.getDefaultLayoutId()));
        dto.setDefaultWorkflowId(objectIdToString(domainObject.getDefaultWorkflowId()));
        if (domainObject.getProperties() != null) {
            dto.setProperties(
                    new java.util.ArrayList<>(domainObject.getProperties().stream()
                            .map(zoonPropertyMapper::domainObj2InputRequestObj)
                            .toList())
            );
        } else {
            dto.setProperties(new java.util.ArrayList<>());
        }
        if (domainObject.getJobs() != null) {
            dto.setJobs(
                    new java.util.ArrayList<>(domainObject.getJobs().stream()
                            .map(zoonJobMapper::domainObj2InputRequestObj)
                            .toList())
            );
        } else {
            dto.setJobs(new java.util.ArrayList<>());
        }
        if (domainObject.getActions() != null) {
            dto.setActions(
                    new java.util.ArrayList<>(domainObject.getActions().stream()
                            .map(zoonActionMapper::domainObj2InputRequestObj)
                            .toList())
            );
        } else {
            dto.setActions(new java.util.ArrayList<>());
        }
        if (domainObject.getPermissions() != null) {
            dto.setPermissions(
                    new java.util.ArrayList<>(domainObject.getPermissions().stream()
                            .map(zoonPermissionMapper::domainObj2InputRequestObj)
                            .toList())
            );
        } else {
            dto.setPermissions(new java.util.ArrayList<>());
        }
        if (domainObject.getContents() != null) {
            dto.setContents(
                    new java.util.ArrayList<>(domainObject.getContents().stream()
                            .map(zoonContentMapper::domainObj2InputRequestObj)
                            .toList())
            );
        } else {
            dto.setContents(new java.util.ArrayList<>());
        }
        if (domainObject.getStructuredProperties() != null) {
            dto.setStructuredProperties(
                    new java.util.ArrayList<>(domainObject.getStructuredProperties().stream()
                            .map(zoonStructuredPropertyMapper::domainObj2InputRequestObj)
                            .toList())
            );
        } else {
            dto.setStructuredProperties(new java.util.ArrayList<>());
        }
        if (domainObject.getWorkflows() != null) {
            dto.setWorkflows(
                    new java.util.ArrayList<>(domainObject.getWorkflows().stream()
                            .map(zoonWorkflowMapper::domainObj2InputRequestObj)
                            .toList())
            );
        } else {
            dto.setWorkflows(new java.util.ArrayList<>());
        }
        if (domainObject.getPolicies() != null) {
            dto.setPolicies(
                    new java.util.ArrayList<>(domainObject.getPolicies().stream()
                            .map(zoonPolicyMapper::domainObj2InputRequestObj)
                            .toList())
            );
        } else {
            dto.setPolicies(new java.util.ArrayList<>());
        }
        if (domainObject.getLayouts() != null) {
            dto.setLayouts(
                    new java.util.ArrayList<>(domainObject.getLayouts().stream()
                            .map(zoonLayoutMapper::domainObj2InputRequestObj)
                            .toList())
            );
        } else {
            dto.setLayouts(new java.util.ArrayList<>());
        }
        dto.setTasks(domainObject.getTasks());
        dto.setZoonEntity(domainObject.isZoonEntity());
        dto.setZoonNote(domainObject.isZoonNote());
        dto.setZoonAttachment(domainObject.isZoonAttachment());
        dto.setZoonTag(domainObject.isZoonTag());
        dto.setZoonDoc(domainObject.isZoonDoc());
        dto.setZoonFolder(domainObject.isZoonFolder());
        // In uscita si espone il valore effettivo: l'Admin UI mostra un interruttore, non un null.
        dto.setShowInClientCatalog(domainObject.isShownInClientCatalog());
        dto.setSystemEntity(domainObject.isSystemEntity());
        dto.setDeliveryStatus(domainObject.getStatus().getValue());
        dto.setModificationDate(domainObject.getModificationDate());
        dto.setCreationDate(domainObject.getCreationDate());
        dto.setModificationUser(domainObject.getModificationUser());
        dto.setCreationUser(domainObject.getCreationUser());

        return dto;
    }

    private String objectIdToString(ObjectId id) {
        if (id != null) {
            return id.toHexString();
        }
        return null;
    }

    private ObjectId stringToObjectId(String id) {
        if (id != null && !id.isEmpty()) {
            return new ObjectId(id);
        }
        return null;
    }
}
