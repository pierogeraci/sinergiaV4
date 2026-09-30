package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonAction;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonActionDocument;
import org.springframework.stereotype.Component;

@Component
public class ZoonActionToDocumentMapper implements DomainObj2OutputObjMapper<ZoonAction, ZoonActionDocument> {

    private final ComponentToDocumentMapper componentToDocumentMapper;

    public ZoonActionToDocumentMapper(ComponentToDocumentMapper componentToDocumentMapper) {
        this.componentToDocumentMapper = componentToDocumentMapper;
    }

    @Override
    public ZoonActionDocument domainObj2OutputObject(ZoonAction domain) {
        ZoonActionDocument document = new ZoonActionDocument();
        document.setId(domain.getId());
        document.setName(domain.getName());
        document.setLabelIT(domain.getLabel().getIt());
        document.setLabelEN(domain.getLabel().getEn());
        document.setRuleId(domain.getRuleId());
        document.setRuleDisplayName(domain.getRuleDisplayName());
        document.setComponents(domain.getComponents() != null ?
                domain.getComponents().stream()
                        .map(componentToDocumentMapper::domainObj2OutputObject)
                        .toList() :
                null);
        document.setPreExecutionScript(domain.getPreExecutionScript());
        document.setPostExecutionScript(domain.getPostExecutionScript());
        document.setHidingCondition(domain.getHidingCondition());
        document.setDisabledCondition(domain.getDisabledCondition());
        document.setConfirmationMessage(domain.getConfirmationMessage());
        document.setCssClass(domain.getCssClass());
        document.setIcon(domain.getIcon());
        document.setIconColor(domain.getIconColor());
        document.setType(domain.getType().name());
        document.setModificationDate(domain.getModificationDate());
        document.setCreationDate(domain.getCreationDate());
        document.setModificationUser(domain.getModificationUser());
        document.setCreationUser(domain.getCreationUser());
        return document;
    }

    @Override
    public ZoonAction outputObj2DomainObj(ZoonActionDocument entity) {
        ZoonAction zoonAction = new ZoonAction();
        zoonAction.setId(entity.getId());
        zoonAction.setName(entity.getName());
        zoonAction.setLabel(new Multilingual(entity.getLabelIT(), entity.getLabelEN()));
        zoonAction.setRuleId(entity.getRuleId());
        zoonAction.setRuleDisplayName(entity.getRuleDisplayName());
        zoonAction.setComponents(entity.getComponents() != null ?
                entity.getComponents().stream()
                        .map(componentToDocumentMapper::outputObj2DomainObj)
                        .toList() :
                null);
        zoonAction.setPreExecutionScript(entity.getPreExecutionScript());
        zoonAction.setPostExecutionScript(entity.getPostExecutionScript());
        zoonAction.setHidingCondition(entity.getHidingCondition());
        zoonAction.setDisabledCondition(entity.getDisabledCondition());
        zoonAction.setConfirmationMessage(entity.getConfirmationMessage());
        zoonAction.setCssClass(entity.getCssClass());
        zoonAction.setIcon(entity.getIcon());
        zoonAction.setIconColor(entity.getIconColor());
        zoonAction.setType(ZoonAction.ZoonActionType.valueOf(entity.getType().toUpperCase()));
        zoonAction.setModificationDate(entity.getModificationDate());
        zoonAction.setCreationDate(entity.getCreationDate());
        zoonAction.setModificationUser(entity.getModificationUser());
        zoonAction.setCreationUser(entity.getCreationUser());

        return zoonAction;
    }

}
