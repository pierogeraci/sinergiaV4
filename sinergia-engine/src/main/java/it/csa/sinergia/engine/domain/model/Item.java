/*
 * COPYRIGHT (C) 2006-2016 HNDigee S.r.l. All rights reserved.
 */
package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.LinkedHashMap;
import java.util.Map;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Item {

    private ItemDTO itemDTO;
    private String tenantId;
    private String containerId;
    private String processId;
    private ObjectId id;
    private Map<String, Object> currentUserInfo;
    private TaskSummaryDocument taskSummary;


    public Item(ItemDTO itemDTO) {
        this.itemDTO = itemDTO;
        if (itemDTO != null) {
            // NB: niente fallback su data.jcrUUID — nei documenti storici quel campo può
            // contenere un id stale/di un'altra entità e causerebbe salvataggi sul record sbagliato.
            String itemId = (String) itemDTO.getData().get(PROPERTY_ITEM_ID);
            if (itemId != null && !itemId.isEmpty() && ObjectId.isValid(itemId)) {
                this.id = new ObjectId(itemId);
            }
        }
    }

    public void setContexVariable(String tenantId, String containerId, String processId, Map<String, Object> currentUserInfo) {
        this.tenantId = tenantId;
        this.containerId = containerId;
        this.processId = processId;
        this.currentUserInfo = currentUserInfo;
    }

    public Long getWorkflowInstanceId() {
        String v = this.itemDTO.getWorkflowInstanceId();
        return (v == null || v.isEmpty()) ? null : Long.parseLong(v);
    }

    public Long getWorkflowTaskId() {
        String v = this.itemDTO.getWorkflowTaskId();
        return (v == null || v.isEmpty()) ? null : Long.parseLong(v);
    }

    public Object getPropertyValue(String propertyName) {
        return this.itemDTO.getData().get(propertyName);
    }

    public void setPropertyValue(String propertyName, String propertyValue) {
        this.itemDTO.getData().put(propertyName, propertyValue);
    }

    public String getCollectionName() {
        return this.itemDTO.getData().get(PROPERTY_ENTITY_NAME) + INSTANCES;
    }

    public String getEntityName() {
        return this.itemDTO.getEntityName();
    }

    public String getTitle() {
        return this.itemDTO.getTitle();
    }

    public Map<String, Object> getWorkflow() {
        return this.itemDTO.getWorkflow();
    }

    public Multilingual getWorkflowStateMultilingualLabel() {
        return this.itemDTO.getWorkflowStateMultilingualLabel();
    }

    public LinkedHashMap<String, Object> getData() {
        return this.itemDTO.getData();
    }

    public ObjectId getSinergiaEntityModelId() {
        return this.itemDTO.getSinergiaEntityModelId();
    }

    /** Padre diretto nella gerarchia a cartelle. {@code null} alla radice. */
    public ObjectId getSinergiaParentId() {
        return this.itemDTO.getSinergiaParentId();
    }

    /** Catena antenati dalla radice al padre diretto. Vuota alla radice, mai {@code null}. */
    public java.util.List<ObjectId> getSinergiaAncestors() {
        java.util.List<ObjectId> ancestors = this.itemDTO.getSinergiaAncestors();
        return ancestors != null ? ancestors : new java.util.ArrayList<>();
    }

    /** Cartelle aggiuntive collegate; non include il padre principale. */
    public java.util.List<ObjectId> getSinergiaLinkedFolderIds() {
        java.util.List<ObjectId> linkedFolderIds = this.itemDTO.getSinergiaLinkedFolderIds();
        return linkedFolderIds != null ? linkedFolderIds : new java.util.ArrayList<>();
    }

    /** Id del modello di entità in esadecimale; {@code null} se assente. */
    public String getSinergiaEntityModelIdHex() {
        ObjectId id = getSinergiaEntityModelId();
        return id == null ? null : id.toHexString();
    }

    /** Padre diretto nella gerarchia a cartelle in esadecimale; {@code null} alla radice. */
    public String getSinergiaParentIdHex() {
        ObjectId id = getSinergiaParentId();
        return id == null ? null : id.toHexString();
    }

    /** Antenati in esadecimale, dalla radice al padre diretto. Vuota alla radice, mai {@code null}. */
    public java.util.List<String> getSinergiaAncestorsHex() {
        java.util.List<String> result = new java.util.ArrayList<>();
        for (ObjectId id : getSinergiaAncestors()) {
            if (id != null) {
                result.add(id.toHexString());
            }
        }
        return result;
    }

}
