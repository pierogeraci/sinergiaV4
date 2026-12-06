package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class SinergiaEntityDocumentMapper implements DomainObj2OutputObjMapper<SinergiaEntity, SinergiaEntityDocument> {

    private final SinergiaPropertyDocumentMapper zoonPropertyMapper;
    private final SinergiaJobDocumentMapper zoonJobMapper;
    private final SinergiaActionToDocumentMapper zoonActionMapper;
    private final SinergiaPermissionToDocumentMapper zoonPermissionMapper;
    private final SinergiaContentToDocumentMapper zoonContentMapper;
    private final SinergiaStructuredPropertyDocumentMapper zoonStructuredPropertyMapper;
    private final SinergiaWorkflowToDocumentMapper zoonWorkflowMapper;
    private final SinergiaPolicyToDocumentMapper zoonPolicyMapper;
    private final SinergiaLayoutToDocumentMapper zoonLayoutMapper;

    public SinergiaEntityDocumentMapper(SinergiaPropertyDocumentMapper zoonPropertyMapper, SinergiaJobDocumentMapper zoonJobMapper, SinergiaActionToDocumentMapper zoonActionMapper, SinergiaPermissionToDocumentMapper zoonPermissionMapper, SinergiaPermissionToDocumentMapper zoonPermissionToDocumentMapper, SinergiaStructuredPropertyDocumentMapper zoonStructuredPropertyMapper, SinergiaContentToDocumentMapper zoonContentMapper, SinergiaWorkflowToDocumentMapper zoonWorkflowMapper, SinergiaPolicyToDocumentMapper zoonPolicyMapper, SinergiaLayoutToDocumentMapper zoonLayoutMapper) {
        this.zoonPropertyMapper = zoonPropertyMapper;
        this.zoonJobMapper = zoonJobMapper;
        this.zoonActionMapper = zoonActionMapper;
        this.zoonPermissionMapper = zoonPermissionMapper;
        this.zoonStructuredPropertyMapper = zoonStructuredPropertyMapper;
        this.zoonContentMapper = zoonContentMapper;
        this.zoonWorkflowMapper = zoonWorkflowMapper;
        this.zoonPolicyMapper = zoonPolicyMapper;
        this.zoonLayoutMapper = zoonLayoutMapper;
    }

    @Override
    public SinergiaEntityDocument domainObj2OutputObject(SinergiaEntity domain) {

        SinergiaEntityDocument document = new SinergiaEntityDocument();
        document.setId(domain.getId());
        document.setEntityName(domain.getEntityName());
        document.setParentId(domain.getParentId());
        document.setLabelSingleIT(domain.getLabelSingle().getIt());
        document.setLabelSingleEN(domain.getLabelSingle().getEn());
        document.setLabelMultiIT(domain.getLabelMulti().getIt());
        document.setLabelMultiEN(domain.getLabelMulti().getEn());
        document.setSearchable(domain.isSearchable());
        document.setCreatable(domain.isCreatable());
        document.setCustom(domain.isCustom());
        document.setIcon(domain.getIcon());
        document.setColor(domain.getColor());
        document.setValidationRuleId(domain.getValidationRuleId());
        document.setSecurityRuleId(domain.getSecurityRuleId());
        document.setTitleRuleId(domain.getTitleRuleId());
        document.setJsScript(domain.getJsScript());
        if (domain.getTemplateHtml() != null) {
            document.setTemplateHtml(domain.getTemplateHtml().name());
        }
        document.setDefaultLayoutId(domain.getDefaultLayoutId());
        document.setOpenPropertyName(domain.getOpenPropertyName());
        document.setTableColumnOrder(domain.getTableColumnOrder() == null ? null
                : new ArrayList<>(domain.getTableColumnOrder()));
        document.setDefaultWorkflowId(domain.getDefaultWorkflowId());
        if (domain.getProperties() != null) {
            document.setProperties(new java.util.ArrayList<>(domain.getProperties().stream().map(zoonPropertyMapper::domainObj2OutputObject).toList()));
        } else {
            document.setProperties(new ArrayList<>());
        }
        if (domain.getStructuredProperties() != null) {
            document.setStructuredProperties(new java.util.ArrayList<>(domain.getStructuredProperties().stream().map(zoonStructuredPropertyMapper::domainObj2OutputObject).toList()));
        } else {
            document.setStructuredProperties(new ArrayList<>());
        }
        if (domain.getJobs() != null) {
            document.setJobs(new java.util.ArrayList<>(domain.getJobs().stream().map(zoonJobMapper::domainObj2OutputObject).toList()));
        } else {
            document.setJobs(new ArrayList<>());
        }
        if (domain.getActions() != null) {
            document.setActions(new java.util.ArrayList<>(domain.getActions().stream().map(zoonActionMapper::domainObj2OutputObject).toList()));
        } else {
            document.setActions(new ArrayList<>());
        }
        if (domain.getPermissions() != null) {
            document.setPermissions(new java.util.ArrayList<>(domain.getPermissions().stream().map(zoonPermissionMapper::domainObj2OutputObject).toList()));
        } else {
            document.setPermissions(new ArrayList<>());
        }
        if (domain.getContents() != null) {
            document.setContents(new java.util.ArrayList<>(domain.getContents().stream().map(zoonContentMapper::domainObj2OutputObject).toList()));
        } else {
            document.setContents(new ArrayList<>());
        }
        if (domain.getWorkflows() != null) {
            document.setWorkflows(new java.util.ArrayList<>(domain.getWorkflows().stream().map(zoonWorkflowMapper::domainObj2OutputObject).toList()));
        } else {
            document.setWorkflows(new ArrayList<>());
        }
        if (domain.getPolicies() != null) {
            document.setPolicies(new java.util.ArrayList<>(domain.getPolicies().stream().map(zoonPolicyMapper::domainObj2OutputObject).toList()));
        } else {
            document.setPolicies(new ArrayList<>());
        }
        if (domain.getLayouts() != null) {
            document.setLayouts(new java.util.ArrayList<>(domain.getLayouts().stream().map(zoonLayoutMapper::domainObj2OutputObject).toList()));
        } else {
            document.setLayouts(new ArrayList<>());
        }
        document.setTasks(domain.getTasks());
        document.setSinergiaEntity(domain.isSinergiaEntity());
        document.setSinergiaNote(domain.isSinergiaNote());
        document.setSinergiaAttachment(domain.isSinergiaAttachment());
        document.setSinergiaTag(domain.isSinergiaTag());
        document.setSinergiaDoc(domain.isSinergiaDoc());
        document.setSinergiaFolder(domain.isSinergiaFolder());
        // Pass-through: null resta null sul documento e vale come visibile in lettura.
        document.setShowInClientCatalog(domain.getShowInClientCatalog());
        document.setShowAuditColumns(domain.getShowAuditColumns());
        document.setFoldersColumnConfig(domain.getFoldersColumnConfig());
        document.setSystemEntity(domain.isSystemEntity());
        document.setStatus(domain.getStatus());
        document.setModificationUser(domain.getModificationUser());
        document.setCreationUser(domain.getCreationUser());
        document.setModificationDate(domain.getModificationDate());
        document.setCreationDate(domain.getCreationDate());


        return document;
    }

    @Override
    public SinergiaEntity outputObj2DomainObj(SinergiaEntityDocument entity) {

        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setId(entity.getId());
        sinergiaEntity.setEntityName(entity.getEntityName());
        sinergiaEntity.setEntityId(entity.getId());
        sinergiaEntity.setParentId(entity.getParentId());
        sinergiaEntity.setLabelSingle(new Multilingual(entity.getLabelSingleIT(), entity.getLabelSingleEN()));
        sinergiaEntity.setLabelMulti(new Multilingual(entity.getLabelMultiIT(), entity.getLabelMultiEN()));
        sinergiaEntity.setSearchable(entity.isSearchable());
        sinergiaEntity.setCreatable(entity.isCreatable());
        sinergiaEntity.setCustom(entity.isCustom());
        sinergiaEntity.setIcon(entity.getIcon());
        sinergiaEntity.setColor(entity.getColor());
        sinergiaEntity.setValidationRuleId(entity.getValidationRuleId());
        sinergiaEntity.setSecurityRuleId(entity.getSecurityRuleId());
        sinergiaEntity.setTitleRuleId(entity.getTitleRuleId());
        sinergiaEntity.setJsScript(entity.getJsScript());
        if (entity.getTemplateHtml() != null) {
            sinergiaEntity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.valueOf(entity.getTemplateHtml()));
        }
        sinergiaEntity.setJsScript(entity.getJsScript());
        sinergiaEntity.setDefaultLayoutId(entity.getDefaultLayoutId());
        sinergiaEntity.setOpenPropertyName(entity.getOpenPropertyName());
        sinergiaEntity.setTableColumnOrder(entity.getTableColumnOrder() == null ? null
                : new ArrayList<>(entity.getTableColumnOrder()));
        sinergiaEntity.setDefaultWorkflowId(entity.getDefaultWorkflowId());
        if (entity.getProperties() != null) {
            sinergiaEntity.setProperties(new java.util.ArrayList<>(entity.getProperties().stream().map(zoonPropertyMapper::outputObj2DomainObj).toList()));
        } else {
            sinergiaEntity.setProperties(new ArrayList<>());
        }
        if (entity.getStructuredProperties() != null) {
            sinergiaEntity.setStructuredProperties(new java.util.ArrayList<>(entity.getStructuredProperties().stream().map(zoonStructuredPropertyMapper::outputObj2DomainObj).toList()));
        } else {
            sinergiaEntity.setStructuredProperties(new ArrayList<>());
        }
        if (entity.getJobs() != null) {
            sinergiaEntity.setJobs(new java.util.ArrayList<>(entity.getJobs().stream().map(zoonJobMapper::outputObj2DomainObj).toList()));
        } else {
            sinergiaEntity.setJobs(new ArrayList<>());
        }
        if (entity.getActions() != null) {
            sinergiaEntity.setActions(new java.util.ArrayList<>(entity.getActions().stream().map(zoonActionMapper::outputObj2DomainObj).toList()));
        } else {
            sinergiaEntity.setActions(new ArrayList<>());
        }
        if (entity.getPermissions() != null) {
            sinergiaEntity.setPermissions(new java.util.ArrayList<>(entity.getPermissions().stream().map(zoonPermissionMapper::outputObj2DomainObj).toList()));
        } else {
            sinergiaEntity.setPermissions(new ArrayList<>());
        }
        if (entity.getContents() != null) {
            sinergiaEntity.setContents(new java.util.ArrayList<>(entity.getContents().stream().map(zoonContentMapper::outputObj2DomainObj).toList()));
        } else {
            sinergiaEntity.setContents(new ArrayList<>());
        }
        if (entity.getWorkflows() != null) {
            sinergiaEntity.setWorkflows(new java.util.ArrayList<>(entity.getWorkflows().stream().map(zoonWorkflowMapper::outputObj2DomainObj).toList()));
        } else {
            sinergiaEntity.setWorkflows(new ArrayList<>());
        }
        if (entity.getPolicies() != null) {
            sinergiaEntity.setPolicies(new java.util.ArrayList<>(entity.getPolicies().stream().map(zoonPolicyMapper::outputObj2DomainObj).toList()));
        } else {
            sinergiaEntity.setPolicies(new ArrayList<>());
        }
        if (entity.getLayouts() != null) {
            sinergiaEntity.setLayouts(new java.util.ArrayList<>(entity.getLayouts().stream().map(zoonLayoutMapper::outputObj2DomainObj).toList()));
        } else {
            sinergiaEntity.setLayouts(new ArrayList<>());
        }
        sinergiaEntity.setTasks(entity.getTasks());
        sinergiaEntity.setSinergiaEntity(entity.isSinergiaEntity());
        sinergiaEntity.setSinergiaNote(entity.isSinergiaNote());
        sinergiaEntity.setSinergiaAttachment(entity.isSinergiaAttachment());
        sinergiaEntity.setSinergiaTag(entity.isSinergiaTag());
        sinergiaEntity.setSinergiaDoc(entity.isSinergiaDoc());
        sinergiaEntity.setSinergiaFolder(entity.isSinergiaFolder());
        // Documenti salvati prima del flag: null resta null e vale come visibile (isShownInClientCatalog).
        sinergiaEntity.setShowInClientCatalog(entity.getShowInClientCatalog());
        sinergiaEntity.setShowAuditColumns(entity.getShowAuditColumns());
        sinergiaEntity.setFoldersColumnConfig(entity.getFoldersColumnConfig());
        sinergiaEntity.setSystemEntity(entity.isSystemEntity());
        sinergiaEntity.setStatus(entity.getStatus());
        sinergiaEntity.setModificationUser(entity.getModificationUser());
        sinergiaEntity.setCreationUser(entity.getCreationUser());
        sinergiaEntity.setModificationDate(entity.getModificationDate());
        sinergiaEntity.setCreationDate(entity.getCreationDate());
        // Chiavi stabili delle policy e riferimenti dei nodi (nome+chiave) sempre allineati: le
        // fotografie scritte sugli item devono restare risolvibili dopo una modifica della policy.
        it.csa.sinergia.engine.domain.utils.PolicyReferences.normalize(sinergiaEntity);

        return sinergiaEntity;
    }
}
