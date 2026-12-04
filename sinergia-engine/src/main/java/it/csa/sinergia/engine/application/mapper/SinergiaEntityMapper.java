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

        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setId(stringToObjectId(inputRequest.getId()));
        sinergiaEntity.setEntityName(inputRequest.getEntityName());
        sinergiaEntity.setParentId(stringToObjectId(inputRequest.getParentId()));
        sinergiaEntity.setCustom(inputRequest.isCustom());
        sinergiaEntity.setLabelSingle(new Multilingual(inputRequest.getLabelSingleIT(), inputRequest.getLabelSingleEN()));
        sinergiaEntity.setLabelMulti(new Multilingual(inputRequest.getLabelMultiIT(), inputRequest.getLabelMultiEN()));
        sinergiaEntity.setIcon(inputRequest.getIcon());
        sinergiaEntity.setColor(inputRequest.getColor());
        sinergiaEntity.setSearchable(inputRequest.isSearchable());
        sinergiaEntity.setCreatable(inputRequest.isCreatable());
        sinergiaEntity.setValidationRuleId(stringToObjectId(inputRequest.getValidationRuleId()));
        sinergiaEntity.setSecurityRuleId(stringToObjectId(inputRequest.getSecurityRuleId()));
        sinergiaEntity.setTitleRuleId(stringToObjectId(inputRequest.getTitleRuleId()));
        sinergiaEntity.setJsScript(inputRequest.getJsScript());
        if (inputRequest.getTemplateHtml() != null) {
            sinergiaEntity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.valueOf(inputRequest.getTemplateHtml().toUpperCase()));
        }
        sinergiaEntity.setDefaultLayoutId(stringToObjectId(inputRequest.getDefaultLayoutId()));
        sinergiaEntity.setOpenPropertyName(inputRequest.getOpenPropertyName());
        sinergiaEntity.setTableColumnOrder(inputRequest.getTableColumnOrder() == null ? null
                : new java.util.ArrayList<>(inputRequest.getTableColumnOrder()));
        sinergiaEntity.setDefaultWorkflowId(stringToObjectId(inputRequest.getDefaultWorkflowId()));
        if (inputRequest.getProperties() != null) {
            sinergiaEntity.setProperties(
                    new java.util.ArrayList<>(inputRequest.getProperties().stream()
                            .filter(p -> !p.isSystemProperty())
                            .map(zoonPropertyMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            sinergiaEntity.setProperties(new java.util.ArrayList<>());
        }
        if (inputRequest.getStructuredProperties() != null) {
            sinergiaEntity.setStructuredProperties(
                    new java.util.ArrayList<>(inputRequest.getStructuredProperties().stream()
                            .map(zoonStructuredPropertyMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            sinergiaEntity.setStructuredProperties(new java.util.ArrayList<>());
        }
        if (inputRequest.getJobs() != null) {
            sinergiaEntity.setJobs(
                    new java.util.ArrayList<>(inputRequest.getJobs().stream()
                            .map(zoonJobMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            sinergiaEntity.setJobs(new java.util.ArrayList<>());
        }
        if (inputRequest.getActions() != null) {
            sinergiaEntity.setActions(
                    new java.util.ArrayList<>(inputRequest.getActions().stream()
                            .map(zoonActionMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            sinergiaEntity.setActions(new java.util.ArrayList<>());
        }
        if (inputRequest.getPermissions() != null) {
            sinergiaEntity.setPermissions(
                    new java.util.ArrayList<>(inputRequest.getPermissions().stream()
                            .map(zoonPermissionMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            sinergiaEntity.setPermissions(new java.util.ArrayList<>());
        }
        if (inputRequest.getContents() != null) {
            sinergiaEntity.setContents(
                    new java.util.ArrayList<>(inputRequest.getContents().stream()
                            .map(zoonContentMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            sinergiaEntity.setContents(new java.util.ArrayList<>());
        }
        if (inputRequest.getWorkflows() != null) {
            sinergiaEntity.setWorkflows(
                    new java.util.ArrayList<>(inputRequest.getWorkflows().stream()
                            .map(zoonWorkflowMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            sinergiaEntity.setWorkflows(new java.util.ArrayList<>());
        }
        if (inputRequest.getPolicies() != null) {
            sinergiaEntity.setPolicies(
                    new java.util.ArrayList<>(inputRequest.getPolicies().stream()
                            .map(zoonPolicyMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            sinergiaEntity.setPolicies(new java.util.ArrayList<>());
        }
        if (inputRequest.getLayouts() != null) {
            sinergiaEntity.setLayouts(
                    new java.util.ArrayList<>(inputRequest.getLayouts().stream()
                            .map(zoonLayoutMapper::inputRequestObj2DomainObj)
                            .toList())
            );
        } else {
            sinergiaEntity.setLayouts(new java.util.ArrayList<>());
        }
        sinergiaEntity.setTasks(inputRequest.getTasks());
        sinergiaEntity.setSinergiaEntity(inputRequest.isSinergiaEntity());
        sinergiaEntity.setSinergiaNote(inputRequest.isSinergiaNote());
        sinergiaEntity.setSinergiaAttachment(inputRequest.isSinergiaAttachment());
        sinergiaEntity.setSinergiaTag(inputRequest.isSinergiaTag());
        sinergiaEntity.setSinergiaDoc(inputRequest.isSinergiaDoc());
        sinergiaEntity.setSinergiaFolder(inputRequest.isSinergiaFolder());
        // Null passa così com'è: il servizio distingue "non inviato" (valore persistito da
        // conservare in aggiornamento) da un false esplicito, che nasconde il tab.
        sinergiaEntity.setShowInClientCatalog(inputRequest.getShowInClientCatalog());
        sinergiaEntity.setShowAuditColumns(inputRequest.getShowAuditColumns());
        sinergiaEntity.setFoldersColumnConfig(inputRequest.getFoldersColumnConfig());
        sinergiaEntity.setSystemEntity(inputRequest.isSystemEntity());
        sinergiaEntity.setStatus(
                SinergiaEntity.SinergiaEntityStatus.fromValue(
                        inputRequest.getDeliveryStatus() != null ? inputRequest.getDeliveryStatus() : 1
                )
        );
        sinergiaEntity.setModificationDate(inputRequest.getModificationDate());
        sinergiaEntity.setCreationDate(inputRequest.getCreationDate());
        sinergiaEntity.setModificationUser(inputRequest.getModificationUser());
        sinergiaEntity.setCreationUser(inputRequest.getCreationUser());


        return sinergiaEntity;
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
        dto.setOpenPropertyName(domainObject.getOpenPropertyName());
        dto.setTableColumnOrder(domainObject.getTableColumnOrder() == null ? null
                : new java.util.ArrayList<>(domainObject.getTableColumnOrder()));
        if (domainObject.getDefaultLayoutId() != null && domainObject.getLayouts() != null) {
            domainObject.getLayouts().stream()
                    .filter(layout -> layout != null && domainObject.getDefaultLayoutId().equals(layout.getId()))
                    .findFirst()
                    .ifPresent(layout -> dto.setDefaultLayoutDisplayName(layout.getName()));
        }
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
        dto.setSinergiaEntity(domainObject.isSinergiaEntity());
        dto.setSinergiaNote(domainObject.isSinergiaNote());
        dto.setSinergiaAttachment(domainObject.isSinergiaAttachment());
        dto.setSinergiaTag(domainObject.isSinergiaTag());
        dto.setSinergiaDoc(domainObject.isSinergiaDoc());
        dto.setSinergiaFolder(domainObject.isSinergiaFolder());
        // In uscita si espone il valore effettivo: l'Admin UI mostra un interruttore, non un null.
        dto.setShowInClientCatalog(domainObject.isShownInClientCatalog());
        dto.setShowAuditColumns(domainObject.isAuditColumnsShown());
        dto.setFoldersColumnConfig(domainObject.effectiveFoldersColumnConfig());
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
