package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonAction;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonActionDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class ZoonActionMapper implements InputObj2DomainObjMapper<ZoonActionDTO, ZoonAction> {

    private final ComponentMapper componentMapper;

    public ZoonActionMapper(ComponentMapper componentMapper) {
        this.componentMapper = componentMapper;
    }

    @Override
    public ZoonAction inputRequestObj2DomainObj(ZoonActionDTO inputRequest) {
        ZoonAction zoonAction = new ZoonAction();
        zoonAction.setId(stringToObjectId(inputRequest.getId()));
        zoonAction.setEntityId(stringToObjectId(inputRequest.getEntityId()));
        zoonAction.setName(inputRequest.getName());
        zoonAction.setLabel(new Multilingual(inputRequest.getLabelIT(), inputRequest.getLabelEN()));
        zoonAction.setRuleId(stringToObjectId(inputRequest.getRuleId()));
        zoonAction.setRuleDisplayName(inputRequest.getRuleDisplayName());
        zoonAction.setComponents(Optional.ofNullable(inputRequest.getComponents())
                .orElse(Collections.emptyList())
                .stream()
                .map(componentMapper::inputRequestObj2DomainObj)
                .collect(Collectors.toList()));
        zoonAction.setPreExecutionScript(inputRequest.getPreExecutionScript());
        zoonAction.setPostExecutionScript(inputRequest.getPostExecutionScript());
        zoonAction.setHidingCondition(inputRequest.getHidingCondition());
        zoonAction.setDisabledCondition(inputRequest.getDisabledCondition());
        zoonAction.setConfirmationMessage(inputRequest.getConfirmationMessage());
        zoonAction.setCssClass(inputRequest.getCssClass());
        zoonAction.setIcon(inputRequest.getIcon());
        zoonAction.setIconColor(inputRequest.getIconColor());
        zoonAction.setType(ZoonAction.ZoonActionType.valueOf(inputRequest.getType().toUpperCase()));

        return zoonAction;
    }

    @Override
    public ZoonActionDTO domainObj2InputRequestObj(ZoonAction domainObject) {
        ZoonActionDTO dto = new ZoonActionDTO();
        dto.setId(objectIdToString(domainObject.getId()));
        dto.setEntityId(objectIdToString(domainObject.getEntityId()));
        dto.setName(domainObject.getName());
        dto.setLabelIT(domainObject.getLabel().getIt());
        dto.setLabelEN(domainObject.getLabel().getEn());
        dto.setRuleId(objectIdToString(domainObject.getRuleId()));
        dto.setRuleDisplayName(domainObject.getRuleDisplayName());
        dto.setComponents(Optional.ofNullable(domainObject.getComponents())
                .orElse(Collections.emptyList())
                .stream()
                .map(componentMapper::domainObj2InputRequestObj)
                .collect(Collectors.toList()));
        dto.setPreExecutionScript(domainObject.getPreExecutionScript());
        dto.setPostExecutionScript(domainObject.getPostExecutionScript());
        dto.setHidingCondition(domainObject.getHidingCondition());
        dto.setDisabledCondition(domainObject.getDisabledCondition());
        dto.setConfirmationMessage(domainObject.getConfirmationMessage());
        dto.setCssClass(domainObject.getCssClass());
        dto.setIcon(domainObject.getIcon());
        dto.setIconColor(domainObject.getIconColor());
        dto.setType(domainObject.getType().toString());
        dto.setCreationDate(domainObject.getCreationDate());
        dto.setModificationDate(domainObject.getModificationDate());
        dto.setCreationUser(domainObject.getCreationUser());
        dto.setModificationUser(domainObject.getModificationUser());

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
