/*
 * COPYRIGHT (C) 2006-2016 HNDigee S.r.l. All rights reserved.
 */
package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import it.csa.sinergia.engine.domain.model.ItemActionDTO;
import it.csa.sinergia.engine.domain.model.ItemPermissionsDTO;
import it.csa.sinergia.engine.domain.model.LabelTranslationDTO;
import it.csa.sinergia.engine.domain.model.Multilingual;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.domain.utils.ConstResponse.MY_PROFILE;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ItemDTO {

    private LinkedHashMap<String, Object> data = new LinkedHashMap<>();
    private ItemPermissionsDTO permissions = new ItemPermissionsDTO();
    private List<ItemActionDTO> actions = new ArrayList<>();
    private LinkedHashMap<String, List<String>> requiredAsset = new LinkedHashMap<>();
    private String type;
    @JsonSerialize(using = ToStringSerializer.class)
    @JsonDeserialize(using = ObjectIdHexDeserializer.class)
    private ObjectId sinergiaEntityModelId;
    /** Padre diretto nella gerarchia a cartelle. {@code null} alla radice. Vedi {@link ItemDocument}. */
    @JsonSerialize(using = ToStringSerializer.class)
    @JsonDeserialize(using = ObjectIdHexDeserializer.class)
    private ObjectId sinergiaParentId;
    /** Catena antenati dalla radice al padre diretto. Vuota alla radice, mai {@code null}. */
    @JsonSerialize(contentUsing = ToStringSerializer.class)
    @JsonDeserialize(contentUsing = ObjectIdHexDeserializer.class)
    private List<ObjectId> sinergiaAncestors = new ArrayList<>();
    /**
     * Collegamenti secondari a cartelle, distinti dal padre principale. Non sono
     * esposti nel DTO pubblico: una lettura successiva li restituisce solo dopo aver
     * verificato la visibilità delle cartelle; solo le operazioni server dedicate
     * possono aggiungere o rimuovere collegamenti.
     */
    @JsonIgnore
    @JsonSerialize(contentUsing = ToStringSerializer.class)
    @JsonDeserialize(contentUsing = ObjectIdHexDeserializer.class)
    private List<ObjectId> sinergiaLinkedFolderIds = new ArrayList<>();

    public List<Map<String, Object>> getWorkflowPropertyList() {
        LinkedHashMap<String, Object> data = this.getData();
        return (List<Map<String, Object>>) data.get(PROPERTY_WORKFLOW);
    }

    public Map<String, Object> getWorkflow() {
        List<Map<String, Object>> list = getWorkflowPropertyList();
        return (list != null && !list.isEmpty()) ? list.get(0) : null;
    }

    public String getWorkflowInstanceId() {
        Map<String, Object> wf = getWorkflow();
        return wf != null ? String.valueOf(wf.get(PROPERTY_INSTANCE_ID)) : null;
    }

    public String getWorkflowTaskId() {
        Map<String, Object> wf = getWorkflow();
        return wf != null ? String.valueOf(wf.get(PROPERTY_TASK_ID)) : null;
    }

    public String getTitle() {
        return (String) this.getData().get(PROPERTY_TITLE);
    }

    public Multilingual getWorkflowStateMultilingualLabel() {
        Map<String, Object> wf = this.getWorkflow();
        return wf != null ? Multilingual.from(wf.get("state")) : null;
    }

    public String getEntityName() {
        return (String) this.getData().get(PROPERTY_ENTITY_NAME);
    }

    public static LinkedHashMap<String, Object> getDataItemDTO() {
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put(PROPERTY_ITEM_ID, "itemId");
        data.put(PROPERTY_FAVORITE, "0");
        data.put(PROPERTY_HAS_COLLABORATOR, "0");
        data.put(PROPERTY_IS_COLLABORATOR, "0");
        data.put(PROPERTY_MATCHING_SEARCH, List.of(new Multilingual("Tag"), new Multilingual("Asset")));
        data.put(PROPERTY_CONTAINER_ID, "entityContainerId");
        data.put(PROPERTY_ENTITY_NAME, "entityType");
        data.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, new LabelTranslationDTO("et.EntityType"));
        data.put(PROPERTY_REPR, new Multilingual("title"));
        data.put(PROPERTY_ROLE_ID, "entityContainerId");
        data.put(PROPERTY_GROUP_ID, "entityContainerEntityContainerId");
        data.put(PROPERTY_TITLE, "title");

        data.put("propertiesName1", "propertiesValue1");
        data.put("propertiesName2", "propertiesValue2");

        LinkedHashMap<String, Object> record = getRecordStructuredProperty();
        data.put("structuredPropertyName1", record);
        data.put("structuredPropertyName2", record);

        Map<String, Object> workflowMap = Map.of(
                PROPERTY_WORKFLOW_PROPERTY_STATE, new LabelTranslationDTO("translations"),
                PROPERTY_INSTANCE_ID, "instanceId",
                PROPERTY_TASK_ID, "taskId"
        );
        data.put(PROPERTY_WORKFLOW, List.of(workflowMap));

        LinkedHashMap<String, Object> asset = new LinkedHashMap<>();
        asset.put(PROPERTY_ENTITY_NAME, "entityType");
        asset.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, new LabelTranslationDTO("et.entityType"));
        LinkedHashMap<String, Object> itemAsset = getItemAsset();
        asset.put(PROPERTY_ASSET_LIST, List.of(itemAsset, itemAsset));

        LinkedHashMap<String, Object> sinergiaFileAsset = new LinkedHashMap<>();
        sinergiaFileAsset.put((String) asset.get(PROPERTY_ENTITY_NAME), asset);
        data.put(PROPERTY_ZOON_FILE_ASSET, sinergiaFileAsset);

        return data;
    }

    public static LinkedHashMap<String, Object> getItemAsset() {
        LinkedHashMap<String, Object> itemAsset = new LinkedHashMap<>();
        itemAsset.put(PROPERTY_ITEM_ID, "entityId"); //"jcrUUID"
        itemAsset.put(PROPERTY_ENTITY_NAME, "entityType"); //"entityJcrName"
        itemAsset.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, new LabelTranslationDTO("et.entityType"));  //la chiave è "entityLabelMultilingual"
        itemAsset.put("propertiesName1", "propertiesValue1");
        itemAsset.put("propertiesName2", "propertiesValue2");
        LinkedHashMap<String, Object> record = getRecordStructuredProperty();
        itemAsset.put("structuredPropertyName1", record);
        itemAsset.put("structuredPropertyName2", record);
        LinkedHashMap<String, Object> owner = getWeakReference();
        owner.put(MY_PROFILE, Boolean.TRUE);
        itemAsset.put(PROPERTY_OWNER, owner);
        itemAsset.put(PROPERTY_ZOON_ASSET_VERSION, "version"); //"version"
        return itemAsset;
    }

    private static LinkedHashMap<String, Object> getRecordStructuredProperty() {
        LinkedHashMap<String, Object> record = new LinkedHashMap<>();
        record.put(PROPERTY_STRUCTURED_ID, "structuredPropertyRecordId");
        record.put("propertyDefinitionName1", "propertyDefinitionValue1");
        record.put("propertyDefinitionName2", "propertyDefinitionValue2");
        return record;
    }

    public static LinkedHashMap<String, Object> getWeakReference() {
        LinkedHashMap<String, Object> owner = new LinkedHashMap();
        owner.put(PROPERTY_ITEM_ID, "weakReferenceEntityId");
        owner.put(PROPERTY_ENTITY_NAME, "entityType");
        owner.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, new LabelTranslationDTO("et.entityType"));
        owner.put(PROPERTY_REPR, new Multilingual("title"));
        return owner;
    }

    public static LinkedHashMap<String, List<String>> getRequiredAssetItemDTO() {
        LinkedHashMap<String, List<String>> requiredAssets = new LinkedHashMap<>();
        requiredAssets.put("containedEntityTypeDefinitionName", List.of("propertiesName1", "propertiesName2"));
        return requiredAssets;
    }

    public static List<ItemActionDTO> getActionsItemDTO() {
        ItemActionDTO itemActionDTO = new ItemActionDTO();
        itemActionDTO.setName("name");
        itemActionDTO.setColor("color");
        itemActionDTO.setIcon("icon");
        itemActionDTO.setSystem(false);
        itemActionDTO.setLabelMultilingual(new Multilingual("labelTranslations"));
        itemActionDTO.setDisabledIf("disabledIf");
        itemActionDTO.setHiddenIf("hiddenIf");
        itemActionDTO.setPostAction("postExecution");
        itemActionDTO.setPreAction("preExecution");
        itemActionDTO.setActionType("customActionType");
        itemActionDTO.setRequired(List.of("propertiesName1", "propertiesName2"));
        return List.of(itemActionDTO, itemActionDTO);
    }

    public static ItemPermissionsDTO getPermissionsItemDTO() {
        ItemPermissionsDTO itemPermissionsDTO = new ItemPermissionsDTO();
        itemPermissionsDTO.addVisible("entityType_propertyName");
        itemPermissionsDTO.addVisible("entityType_structureName");
        itemPermissionsDTO.addVisible("entityType_containedEntityName");
        itemPermissionsDTO.addVisible("entityType_assetName");
        itemPermissionsDTO.addWritable("entityType_propertyName");
        itemPermissionsDTO.addWritable("entityType_structureName");
        itemPermissionsDTO.addWritable("entityType_containedEntityName");
        itemPermissionsDTO.addWritable("entityType_assetName");
        itemPermissionsDTO.addAddable("entityType_propertyName");
        itemPermissionsDTO.addAddable("entityType_structureName");
        itemPermissionsDTO.addAddable("entityType_containedEntityName");
        itemPermissionsDTO.addAddable("entityType_assetName");
        itemPermissionsDTO.addRemovable("entityType_propertyName");
        itemPermissionsDTO.addRemovable("entityType_structureName");
        itemPermissionsDTO.addRemovable("entityType_containedEntityName");
        itemPermissionsDTO.addRemovable("entityType_assetName");
        return itemPermissionsDTO;
    }

}
