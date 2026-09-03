package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.GroupManagementInterface;
import it.hndigee.zoonengine.application.inputport.ProfileManagementInterface;
import it.hndigee.zoonengine.application.inputport.RoleManagementInterface;
import it.hndigee.zoonengine.application.inputport.RuleUseCase;
import it.hndigee.zoonengine.application.inputport.UserManagementInterface;
import it.hndigee.zoonengine.application.inputport.ZoonApplicationRoleUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonPolicyUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonPropertyUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonSDKUseCase;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.model.Reference;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.domain.model.ZoonProperty;
import it.hndigee.zoonengine.infrastructure.mapper.ItemDocumentMapper;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ItemDocument;
import it.hndigee.zoonengine.infrastructure.rest.data.response.wsimpl.RelatedItem;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemServiceRelatedItemsTest {

    private static final String TENANT_ID = "tenant";
    private static final String COLLECTION_NAME = "Documento";
    private static final ObjectId ITEM_ID = new ObjectId("64b64c3f1f2d4a0012345678");
    private static final ObjectId ENTITY_ID = new ObjectId("64b64c3f1f2d4a0012345679");

    @Mock
    private ZoonEntityUseCase zoonEntityUseCase;
    @Mock
    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    @Mock
    private RuleUseCase ruleUseCase;
    @Mock
    private ZoonSDKUseCase zoonSDKUseCase;
    @Mock
    private ProfileManagementInterface profileManagementInterface;
    @Mock
    private RoleManagementInterface roleManagementInterface;
    @Mock
    private ZoonApplicationRoleUseCase zoonApplicationRoleUseCase;
    @Mock
    private GroupManagementInterface groupManagementInterface;
    @Mock
    private UserManagementInterface userManagementInterface;
    @Mock
    private ZoonPolicyUseCase zoonPolicyUseCase;
    @Mock
    private ZoonPropertyUseCase zoonPropertyUseCase;

    private ItemService itemService;

    @BeforeEach
    void setUp() {
        itemService = new ItemService(
                zoonEntityUseCase,
                mongoDbOutputPort,
                ruleUseCase,
                zoonSDKUseCase,
                new ItemDocumentMapper(),
                profileManagementInterface,
                roleManagementInterface,
                zoonApplicationRoleUseCase,
                groupManagementInterface,
                userManagementInterface,
                zoonPolicyUseCase,
                zoonPropertyUseCase);
    }

    @Test
    void getRelatedItemsResolvesLogicalEntityNameToInstancesCollection() {
        ItemDocument itemDocument = itemDocument();
        ZoonEntity entity = entity();
        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(zoonEntityUseCase.findById(eq(ENTITY_ID), eq(TENANT_ID))).thenReturn(entity);

        assertThat(itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME)).isEmpty();

        verify(mongoDbOutputPort).findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class));
    }

    @Test
    void getRelatedItemsIgnoresMissingWeakReferenceValuesAndReferences() {
        ItemDocument itemDocument = itemDocument();
        ZoonProperty weakReference = new ZoonProperty();
        weakReference.setPropertyName("relatedDocuments");
        weakReference.setType(ZoonProperty.ZoonPropertyType.WEAKREFERENCE);
        weakReference.setEntityReferenceList(new ArrayList<>(Arrays.asList(
                null,
                new Reference(null, "Documento", null, null, null))));
        ZoonEntity entity = entity();
        entity.setProperties(new ArrayList<>(List.of(weakReference)));
        LinkedHashMap<String, Object> incompleteWeakReference = new LinkedHashMap<>();
        itemDocument.getData().put("relatedDocuments", new ArrayList<>(List.of(incompleteWeakReference)));

        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(zoonEntityUseCase.findById(eq(ENTITY_ID), eq(TENANT_ID))).thenReturn(entity);

        assertThat(itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME)).isEmpty();

        verify(zoonEntityUseCase, never()).findById(
                eq((ObjectId) null), eq(TENANT_ID));
    }

    @Test
    void getRelatedItemsFallsBackToCurrentEntityDefinitionWhenTheStoredVersionIsRetired() {
        ItemDocument itemDocument = itemDocument();
        itemDocument.getData().put("entityName", COLLECTION_NAME);
        ZoonEntity currentEntity = entity();
        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(zoonEntityUseCase.findById(eq(ENTITY_ID), eq(TENANT_ID)))
                .thenThrow(new ResourceNotFoundBusinessException("ZoonEntity not found with id: " + ENTITY_ID, "RESOURCE_ZOON_ENTITY_NOT_FOUND"));
        when(zoonEntityUseCase.findByNameLastVersion(eq(COLLECTION_NAME), eq(TENANT_ID))).thenReturn(currentEntity);

        assertThat(itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME)).isEmpty();

        verify(zoonEntityUseCase).findByNameLastVersion(eq(COLLECTION_NAME), eq(TENANT_ID));
    }

    @Test
    void getRelatedItemsUsesTheCollectionNameWhenTheItemDataHasNoEntityName() {
        ItemDocument itemDocument = itemDocument();
        itemDocument.setZoonEntityModelId(null);
        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(zoonEntityUseCase.findByNameLastVersion(eq(COLLECTION_NAME), eq(TENANT_ID))).thenReturn(entity());

        assertThat(itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME + "Instances")).isEmpty();
    }

    @Test
    void getRelatedItemsReturnsEmptyListWhenNoEntityDefinitionCanBeResolved() {
        ItemDocument itemDocument = itemDocument();
        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(zoonEntityUseCase.findById(eq(ENTITY_ID), eq(TENANT_ID)))
                .thenThrow(new ResourceNotFoundBusinessException("ZoonEntity not found with id: " + ENTITY_ID, "RESOURCE_ZOON_ENTITY_NOT_FOUND"));
        when(zoonEntityUseCase.findByNameLastVersion(eq(COLLECTION_NAME), eq(TENANT_ID)))
                .thenThrow(new ResourceNotFoundBusinessException("ZoonEntity not found: " + COLLECTION_NAME, "RESOURCE_ZOON_ENTITY_NOT_FOUND"));

        assertThat(itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME)).isEmpty();
    }

    @Test
    void getRelatedItemsSkipsWeakReferencesPointingToARetiredEntity() {
        ItemDocument itemDocument = itemDocument();
        ObjectId referencedEntityId = new ObjectId("64b64c3f1f2d4a001234567a");
        ZoonProperty weakReference = new ZoonProperty();
        weakReference.setPropertyName("relatedDocuments");
        weakReference.setType(ZoonProperty.ZoonPropertyType.WEAKREFERENCE);
        weakReference.setEntityReferenceList(new ArrayList<>(List.of(
                new Reference(referencedEntityId, "Documento", null, null, null))));
        ZoonEntity entity = entity();
        entity.setProperties(new ArrayList<>(List.of(weakReference)));
        LinkedHashMap<String, Object> relatedValue = new LinkedHashMap<>();
        relatedValue.put("itemId", "64b64c3f1f2d4a001234567b");
        itemDocument.getData().put("relatedDocuments", new ArrayList<>(List.of(relatedValue)));

        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(zoonEntityUseCase.findById(eq(ENTITY_ID), eq(TENANT_ID))).thenReturn(entity);
        when(zoonEntityUseCase.findById(eq(referencedEntityId), eq(TENANT_ID)))
                .thenThrow(new ResourceNotFoundBusinessException("ZoonEntity not found with id: " + referencedEntityId, "RESOURCE_ZOON_ENTITY_NOT_FOUND"));

        assertThat(itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME)).isEmpty();
    }

    @Test
    void getRelatedItemsReturnsTheReferencedEntitiesWhenEverythingResolves() {
        ItemDocument itemDocument = itemDocument();
        ObjectId referencedEntityId = new ObjectId("64b64c3f1f2d4a001234567a");
        ZoonProperty weakReference = new ZoonProperty();
        weakReference.setPropertyName("relatedDocuments");
        weakReference.setType(ZoonProperty.ZoonPropertyType.WEAKREFERENCE);
        weakReference.setEntityReferenceList(new ArrayList<>(List.of(
                new Reference(referencedEntityId, "Documento", null, null, null))));
        ZoonEntity entity = entity();
        entity.setProperties(new ArrayList<>(List.of(weakReference)));
        LinkedHashMap<String, Object> relatedValue = new LinkedHashMap<>();
        relatedValue.put("itemId", "64b64c3f1f2d4a001234567b");
        itemDocument.getData().put("relatedDocuments", new ArrayList<>(List.of(relatedValue)));
        ZoonEntity referencedEntity = entity();
        referencedEntity.setEntityName("Documento");

        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(zoonEntityUseCase.findById(eq(ENTITY_ID), eq(TENANT_ID))).thenReturn(entity);
        when(zoonEntityUseCase.findById(eq(referencedEntityId), eq(TENANT_ID))).thenReturn(referencedEntity);

        List<RelatedItem> relatedItems = itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME);

        assertThat(relatedItems).hasSize(1);
        assertThat(relatedItems.get(0).getEntityName()).isEqualTo("Documento");
        assertThat(relatedItems.get(0).getItemList()).containsExactly(relatedValue);
    }

    @Test
    void getRelatedItemsFailsWithResourceNotFoundWhenTheItemDoesNotExist() {
        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void getRelatedItemsFailsWithResourceNotFoundWhenTheItemIdIsNotAnIdentifier() {
        assertThatThrownBy(() -> itemService.getRelatedItems("not-an-object-id", TENANT_ID, COLLECTION_NAME))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    private ItemDocument itemDocument() {
        ItemDocument itemDocument = new ItemDocument();
        itemDocument.setId(ITEM_ID);
        itemDocument.setZoonEntityModelId(ENTITY_ID);
        itemDocument.setData(new LinkedHashMap<>());
        return itemDocument;
    }

    private ZoonEntity entity() {
        ZoonEntity entity = new ZoonEntity();
        entity.setProperties(new ArrayList<>());
        return entity;
    }
}