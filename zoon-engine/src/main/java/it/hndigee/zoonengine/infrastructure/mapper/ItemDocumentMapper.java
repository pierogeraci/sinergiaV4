package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.model.LabelTranslationDTO;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ItemDocument;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonEntityDocument;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ItemDTO;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.*;

@Component
public class ItemDocumentMapper implements DomainObj2OutputObjMapper<Item, ItemDocument> {

    @Override
    public ItemDocument domainObj2OutputObject(Item domain) {

        ItemDocument document = new ItemDocument();
        document.setId(domain.getId());
        document.setTenantId(domain.getTenantId());
        document.setContainerId(domain.getContainerId());
        document.setProcessId(domain.getProcessId());
        document.setActions(domain.getItemDTO().getActions());
        document.setPermissions(domain.getItemDTO().getPermissions());
        document.setRequiredAsset(domain.getItemDTO().getRequiredAsset());
        document.setType(domain.getItemDTO().getType());
        document.setZoonEntityModelId(domain.getItemDTO().getZoonEntityModelId());
        document.setZoonParentId(domain.getItemDTO().getZoonParentId());
        document.setZoonAncestors(domain.getItemDTO().getZoonAncestors() != null
                ? domain.getItemDTO().getZoonAncestors() : new java.util.ArrayList<>());
        document.setCurrentUserInfo(domain.getCurrentUserInfo());
        document.setData(domain.getItemDTO().getData());
        document.setTaskSummary(domain.getTaskSummary());

        return document;
    }

    @Override
    public Item outputObj2DomainObj(ItemDocument entity) {

        Item dto = new Item();
        ItemDTO itemDto = new ItemDTO();
        dto.setId(entity.getId());
        dto.setTenantId(entity.getTenantId());
        dto.setContainerId(entity.getContainerId());
        dto.setProcessId(entity.getProcessId());
        itemDto.setActions(entity.getActions());
        itemDto.setPermissions(entity.getPermissions());
        itemDto.setRequiredAsset(entity.getRequiredAsset());
        itemDto.setType(entity.getType());
        itemDto.setZoonEntityModelId(entity.getZoonEntityModelId());
        // Campo assente sui documenti storici = radice: mai null, per non propagare l'ambiguità
        // "non ancora migrato" vs "è una radice" al resto della catena.
        itemDto.setZoonParentId(entity.getZoonParentId());
        itemDto.setZoonAncestors(entity.getZoonAncestors() != null
                ? entity.getZoonAncestors() : new java.util.ArrayList<>());
        dto.setCurrentUserInfo(entity.getCurrentUserInfo());
        dto.setItemDTO(itemDto);
        dto.setTaskSummary(entity.getTaskSummary());

        LinkedHashMap<String, Object> responseData = entity.getData() != null
                ? new LinkedHashMap<>(entity.getData())
                : new LinkedHashMap<>();
        responseData.put(PROPERTY_CREATION_DATE, entity.getCreationDate());
        responseData.put(PROPERTY_MODIFICATION_DATE, entity.getModificationDate());

        if (entity.getTaskSummary() != null) {
            Map<String, Object> workflowMap = Map.of(
                    PROPERTY_WORKFLOW_PROPERTY_STATE, entity.getTaskSummary().getName() != null ? entity.getTaskSummary().getName() : "",
                    PROPERTY_INSTANCE_ID, entity.getTaskSummary().getProcessInstanceId(),
                    PROPERTY_TASK_ID, entity.getTaskSummary().getTaskId()
            );
            responseData.put(PROPERTY_WORKFLOW, List.of(workflowMap));
        }

        itemDto.setData(responseData);

        return dto;
    }
}
