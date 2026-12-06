package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.LabelTranslationDTO;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;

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
        document.setSinergiaEntityModelId(domain.getItemDTO().getSinergiaEntityModelId());
        document.setSinergiaParentId(domain.getItemDTO().getSinergiaParentId());
        document.setSinergiaAncestors(domain.getItemDTO().getSinergiaAncestors() != null
                ? domain.getItemDTO().getSinergiaAncestors() : new java.util.ArrayList<>());
        document.setSinergiaLinkedFolderIds(domain.getItemDTO().getSinergiaLinkedFolderIds() != null
                ? domain.getItemDTO().getSinergiaLinkedFolderIds() : new java.util.ArrayList<>());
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
        itemDto.setSinergiaEntityModelId(entity.getSinergiaEntityModelId());
        // Campo assente sui documenti storici = radice: mai null, per non propagare l'ambiguità
        // "non ancora migrato" vs "è una radice" al resto della catena.
        itemDto.setSinergiaParentId(entity.getSinergiaParentId());
        itemDto.setSinergiaAncestors(entity.getSinergiaAncestors() != null
                ? entity.getSinergiaAncestors() : new java.util.ArrayList<>());
        itemDto.setSinergiaLinkedFolderIds(entity.getSinergiaLinkedFolderIds() != null
                ? entity.getSinergiaLinkedFolderIds() : new java.util.ArrayList<>());
        dto.setCurrentUserInfo(entity.getCurrentUserInfo());
        dto.setItemDTO(itemDto);
        dto.setTaskSummary(entity.getTaskSummary());

        LinkedHashMap<String, Object> responseData = entity.getData() != null
                ? new LinkedHashMap<>(entity.getData())
                : new LinkedHashMap<>();
        responseData.put(PROPERTY_CREATION_DATE, entity.getCreationDate());
        responseData.put(PROPERTY_MODIFICATION_DATE, entity.getModificationDate());
        responseData.put(it.csa.sinergia.engine.domain.utils.SystemProperties.CREATION_USER, entity.getCreationUser());
        responseData.put(it.csa.sinergia.engine.domain.utils.SystemProperties.MODIFICATION_USER, entity.getModificationUser());

        if (entity.getTaskSummary() != null) {
            Map<String, Object> workflowMap = Map.of(
                    PROPERTY_WORKFLOW_PROPERTY_STATE, entity.getTaskSummary().getName() != null ? entity.getTaskSummary().getName() : "",
                    PROPERTY_INSTANCE_ID, entity.getTaskSummary().getProcessInstanceId(),
                    PROPERTY_TASK_ID, entity.getTaskSummary().getTaskId(),
                    "status", entity.getTaskSummary().getStatus() != null ? entity.getTaskSummary().getStatus() : ""
            );
            responseData.put(PROPERTY_WORKFLOW, List.of(workflowMap));
        }

        itemDto.setData(responseData);

        return dto;
    }
}
