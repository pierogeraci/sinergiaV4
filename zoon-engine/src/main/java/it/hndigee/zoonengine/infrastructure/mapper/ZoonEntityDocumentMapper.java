package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonEntityDocument;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class ZoonEntityDocumentMapper implements DomainObj2OutputObjMapper<ZoonEntity, ZoonEntityDocument> {

    private final ZoonPropertyDocumentMapper zoonPropertyMapper;
    private final ZoonJobDocumentMapper zoonJobMapper;
    private final ZoonActionToDocumentMapper zoonActionMapper;
    private final ZoonPermissionToDocumentMapper zoonPermissionMapper;
    private final ZoonContentToDocumentMapper zoonContentMapper;
    private final ZoonStructuredPropertyDocumentMapper zoonStructuredPropertyMapper;
    private final ZoonWorkflowToDocumentMapper zoonWorkflowMapper;
    private final ZoonPolicyToDocumentMapper zoonPolicyMapper;
    private final ZoonLayoutToDocumentMapper zoonLayoutMapper;

    public ZoonEntityDocumentMapper(ZoonPropertyDocumentMapper zoonPropertyMapper, ZoonJobDocumentMapper zoonJobMapper, ZoonActionToDocumentMapper zoonActionMapper, ZoonPermissionToDocumentMapper zoonPermissionMapper, ZoonPermissionToDocumentMapper zoonPermissionToDocumentMapper, ZoonStructuredPropertyDocumentMapper zoonStructuredPropertyMapper, ZoonContentToDocumentMapper zoonContentMapper, ZoonWorkflowToDocumentMapper zoonWorkflowMapper, ZoonPolicyToDocumentMapper zoonPolicyMapper, ZoonLayoutToDocumentMapper zoonLayoutMapper) {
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
    public ZoonEntityDocument domainObj2OutputObject(ZoonEntity domain) {

        ZoonEntityDocument document = new ZoonEntityDocument();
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
        document.setZoonEntity(domain.isZoonEntity());
        document.setZoonNote(domain.isZoonNote());
        document.setZoonAttachment(domain.isZoonAttachment());
        document.setZoonTag(domain.isZoonTag());
        document.setZoonDoc(domain.isZoonDoc());
        document.setZoonFolder(domain.isZoonFolder());
        // Pass-through: null resta null sul documento e vale come visibile in lettura.
        document.setShowInClientCatalog(domain.getShowInClientCatalog());
        document.setSystemEntity(domain.isSystemEntity());
        document.setStatus(domain.getStatus());
        document.setModificationUser(domain.getModificationUser());
        document.setCreationUser(domain.getCreationUser());
        document.setModificationDate(domain.getModificationDate());
        document.setCreationDate(domain.getCreationDate());


        return document;
    }

    @Override
    public ZoonEntity outputObj2DomainObj(ZoonEntityDocument entity) {

        ZoonEntity zoonEntity = new ZoonEntity();
        zoonEntity.setId(entity.getId());
        zoonEntity.setEntityName(entity.getEntityName());
        zoonEntity.setEntityId(entity.getId());
        zoonEntity.setParentId(entity.getParentId());
        zoonEntity.setLabelSingle(new Multilingual(entity.getLabelSingleIT(), entity.getLabelSingleEN()));
        zoonEntity.setLabelMulti(new Multilingual(entity.getLabelMultiIT(), entity.getLabelMultiEN()));
        zoonEntity.setSearchable(entity.isSearchable());
        zoonEntity.setCreatable(entity.isCreatable());
        zoonEntity.setCustom(entity.isCustom());
        zoonEntity.setIcon(entity.getIcon());
        zoonEntity.setColor(entity.getColor());
        zoonEntity.setValidationRuleId(entity.getValidationRuleId());
        zoonEntity.setSecurityRuleId(entity.getSecurityRuleId());
        zoonEntity.setTitleRuleId(entity.getTitleRuleId());
        zoonEntity.setJsScript(entity.getJsScript());
        if (entity.getTemplateHtml() != null) {
            zoonEntity.setTemplateHtml(ZoonEntity.ZoonEntityTemplate.valueOf(entity.getTemplateHtml()));
        }
        zoonEntity.setJsScript(entity.getJsScript());
        zoonEntity.setDefaultLayoutId(entity.getDefaultLayoutId());
        zoonEntity.setDefaultWorkflowId(entity.getDefaultWorkflowId());
        if (entity.getProperties() != null) {
            zoonEntity.setProperties(new java.util.ArrayList<>(entity.getProperties().stream().map(zoonPropertyMapper::outputObj2DomainObj).toList()));
        } else {
            zoonEntity.setProperties(new ArrayList<>());
        }
        if (entity.getStructuredProperties() != null) {
            zoonEntity.setStructuredProperties(new java.util.ArrayList<>(entity.getStructuredProperties().stream().map(zoonStructuredPropertyMapper::outputObj2DomainObj).toList()));
        } else {
            zoonEntity.setStructuredProperties(new ArrayList<>());
        }
        if (entity.getJobs() != null) {
            zoonEntity.setJobs(new java.util.ArrayList<>(entity.getJobs().stream().map(zoonJobMapper::outputObj2DomainObj).toList()));
        } else {
            zoonEntity.setJobs(new ArrayList<>());
        }
        if (entity.getActions() != null) {
            zoonEntity.setActions(new java.util.ArrayList<>(entity.getActions().stream().map(zoonActionMapper::outputObj2DomainObj).toList()));
        } else {
            zoonEntity.setActions(new ArrayList<>());
        }
        if (entity.getPermissions() != null) {
            zoonEntity.setPermissions(new java.util.ArrayList<>(entity.getPermissions().stream().map(zoonPermissionMapper::outputObj2DomainObj).toList()));
        } else {
            zoonEntity.setPermissions(new ArrayList<>());
        }
        if (entity.getContents() != null) {
            zoonEntity.setContents(new java.util.ArrayList<>(entity.getContents().stream().map(zoonContentMapper::outputObj2DomainObj).toList()));
        } else {
            zoonEntity.setContents(new ArrayList<>());
        }
        if (entity.getWorkflows() != null) {
            zoonEntity.setWorkflows(new java.util.ArrayList<>(entity.getWorkflows().stream().map(zoonWorkflowMapper::outputObj2DomainObj).toList()));
        } else {
            zoonEntity.setWorkflows(new ArrayList<>());
        }
        if (entity.getPolicies() != null) {
            zoonEntity.setPolicies(new java.util.ArrayList<>(entity.getPolicies().stream().map(zoonPolicyMapper::outputObj2DomainObj).toList()));
        } else {
            zoonEntity.setPolicies(new ArrayList<>());
        }
        if (entity.getLayouts() != null) {
            zoonEntity.setLayouts(new java.util.ArrayList<>(entity.getLayouts().stream().map(zoonLayoutMapper::outputObj2DomainObj).toList()));
        } else {
            zoonEntity.setLayouts(new ArrayList<>());
        }
        zoonEntity.setTasks(entity.getTasks());
        zoonEntity.setZoonEntity(entity.isZoonEntity());
        zoonEntity.setZoonNote(entity.isZoonNote());
        zoonEntity.setZoonAttachment(entity.isZoonAttachment());
        zoonEntity.setZoonTag(entity.isZoonTag());
        zoonEntity.setZoonDoc(entity.isZoonDoc());
        zoonEntity.setZoonFolder(entity.isZoonFolder());
        // Documenti salvati prima del flag: null resta null e vale come visibile (isShownInClientCatalog).
        zoonEntity.setShowInClientCatalog(entity.getShowInClientCatalog());
        zoonEntity.setSystemEntity(entity.isSystemEntity());
        zoonEntity.setStatus(entity.getStatus());
        zoonEntity.setModificationUser(entity.getModificationUser());
        zoonEntity.setCreationUser(entity.getCreationUser());
        zoonEntity.setModificationDate(entity.getModificationDate());
        zoonEntity.setCreationDate(entity.getCreationDate());

        return zoonEntity;
    }
}
