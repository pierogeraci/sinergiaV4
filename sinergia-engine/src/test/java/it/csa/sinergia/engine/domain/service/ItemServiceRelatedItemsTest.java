package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.GroupManagementInterface;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.inputport.RoleManagementInterface;
import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.application.inputport.SinergiaApplicationRoleUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaPolicyUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaPropertyUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.RelatedItem;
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
    private SinergiaEntityUseCase sinergiaEntityUseCase;
    @Mock
    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    @Mock
    private RuleUseCase ruleUseCase;
    @Mock
    private SinergiaSDKUseCase sinergiaSDKUseCase;
    @Mock
    private ProfileManagementInterface profileManagementInterface;
    @Mock
    private RoleManagementInterface roleManagementInterface;
    @Mock
    private SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase;
    @Mock
    private GroupManagementInterface groupManagementInterface;
    @Mock
    private UserManagementInterface userManagementInterface;
    @Mock
    private SinergiaPolicyUseCase zoonPolicyUseCase;
    @Mock
    private SinergiaPropertyUseCase zoonPropertyUseCase;

    private ItemService itemService;

    @BeforeEach
    void setUp() {
        itemService = new ItemService(
                sinergiaEntityUseCase,
                mongoDbOutputPort,
                ruleUseCase,
                sinergiaSDKUseCase,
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
    void weakreferenceSearchUsesItemCollectionAndReturnsMatchedItems() {
        SinergiaEntity source = new SinergiaEntity();
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName("campowe");
        property.setEntityReferenceList(new ArrayList<>(List.of(
                new Reference(ENTITY_ID, "progetto", null, null, false))));
        source.setProperties(new ArrayList<>(List.of(property)));
        SinergiaEntity target = new SinergiaEntity();
        target.setEntityName("progetto");
        when(sinergiaEntityUseCase.findByNameLastVersion("pa", TENANT_ID)).thenReturn(source);
        when(sinergiaEntityUseCase.findById(ENTITY_ID, TENANT_ID)).thenReturn(target);
        it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults<ItemDocument> results =
                new it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults<>();
        results.setItems(List.of(itemDocument()));
        when(mongoDbOutputPort.search(org.mockito.ArgumentMatchers.any(), eq(TENANT_ID),
                eq("progettoInstances"), eq(ItemDocument.class))).thenReturn(results);
        assertThat(itemService.searchWeakreference("pa", "campowe", "", TENANT_ID,
                java.util.Map.of())).hasSize(1);
    }

    @Test
    void getRelatedItemsResolvesLogicalEntityNameToInstancesCollection() {
        ItemDocument itemDocument = itemDocument();
        SinergiaEntity entity = entity();
        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(sinergiaEntityUseCase.findById(eq(ENTITY_ID), eq(TENANT_ID))).thenReturn(entity);

        assertThat(itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME)).isEmpty();

        verify(mongoDbOutputPort).findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class));
    }

    @Test
    void getRelatedItemsIgnoresMissingWeakReferenceValuesAndReferences() {
        ItemDocument itemDocument = itemDocument();
        SinergiaProperty weakReference = new SinergiaProperty();
        weakReference.setPropertyName("relatedDocuments");
        weakReference.setType(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
        weakReference.setEntityReferenceList(new ArrayList<>(Arrays.asList(
                null,
                new Reference(null, "Documento", null, null, null))));
        SinergiaEntity entity = entity();
        entity.setProperties(new ArrayList<>(List.of(weakReference)));
        LinkedHashMap<String, Object> incompleteWeakReference = new LinkedHashMap<>();
        itemDocument.getData().put("relatedDocuments", new ArrayList<>(List.of(incompleteWeakReference)));

        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(sinergiaEntityUseCase.findById(eq(ENTITY_ID), eq(TENANT_ID))).thenReturn(entity);

        assertThat(itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME)).isEmpty();

        verify(sinergiaEntityUseCase, never()).findById(
                eq((ObjectId) null), eq(TENANT_ID));
    }

    @Test
    void getRelatedItemsFallsBackToCurrentEntityDefinitionWhenTheStoredVersionIsRetired() {
        ItemDocument itemDocument = itemDocument();
        itemDocument.getData().put("entityName", COLLECTION_NAME);
        SinergiaEntity currentEntity = entity();
        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(sinergiaEntityUseCase.findById(eq(ENTITY_ID), eq(TENANT_ID)))
                .thenThrow(new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + ENTITY_ID, "RESOURCE_ZOON_ENTITY_NOT_FOUND"));
        when(sinergiaEntityUseCase.findByNameLastVersion(eq(COLLECTION_NAME), eq(TENANT_ID))).thenReturn(currentEntity);

        assertThat(itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME)).isEmpty();

        verify(sinergiaEntityUseCase).findByNameLastVersion(eq(COLLECTION_NAME), eq(TENANT_ID));
    }

    @Test
    void getRelatedItemsUsesTheCollectionNameWhenTheItemDataHasNoEntityName() {
        ItemDocument itemDocument = itemDocument();
        itemDocument.setSinergiaEntityModelId(null);
        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(sinergiaEntityUseCase.findByNameLastVersion(eq(COLLECTION_NAME), eq(TENANT_ID))).thenReturn(entity());

        assertThat(itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME + "Instances")).isEmpty();
    }

    @Test
    void getRelatedItemsReturnsEmptyListWhenNoEntityDefinitionCanBeResolved() {
        ItemDocument itemDocument = itemDocument();
        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(sinergiaEntityUseCase.findById(eq(ENTITY_ID), eq(TENANT_ID)))
                .thenThrow(new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + ENTITY_ID, "RESOURCE_ZOON_ENTITY_NOT_FOUND"));
        when(sinergiaEntityUseCase.findByNameLastVersion(eq(COLLECTION_NAME), eq(TENANT_ID)))
                .thenThrow(new ResourceNotFoundBusinessException("SinergiaEntity not found: " + COLLECTION_NAME, "RESOURCE_ZOON_ENTITY_NOT_FOUND"));

        assertThat(itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME)).isEmpty();
    }

    @Test
    void getRelatedItemsSkipsWeakReferencesPointingToARetiredEntity() {
        ItemDocument itemDocument = itemDocument();
        ObjectId referencedEntityId = new ObjectId("64b64c3f1f2d4a001234567a");
        SinergiaProperty weakReference = new SinergiaProperty();
        weakReference.setPropertyName("relatedDocuments");
        weakReference.setType(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
        weakReference.setEntityReferenceList(new ArrayList<>(List.of(
                new Reference(referencedEntityId, "Documento", null, null, null))));
        SinergiaEntity entity = entity();
        entity.setProperties(new ArrayList<>(List.of(weakReference)));
        LinkedHashMap<String, Object> relatedValue = new LinkedHashMap<>();
        relatedValue.put("itemId", "64b64c3f1f2d4a001234567b");
        itemDocument.getData().put("relatedDocuments", new ArrayList<>(List.of(relatedValue)));

        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(sinergiaEntityUseCase.findById(eq(ENTITY_ID), eq(TENANT_ID))).thenReturn(entity);
        when(sinergiaEntityUseCase.findById(eq(referencedEntityId), eq(TENANT_ID)))
                .thenThrow(new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + referencedEntityId, "RESOURCE_ZOON_ENTITY_NOT_FOUND"));

        assertThat(itemService.getRelatedItems(ITEM_ID.toHexString(), TENANT_ID, COLLECTION_NAME)).isEmpty();
    }

    @Test
    void getRelatedItemsReturnsTheReferencedEntitiesWhenEverythingResolves() {
        ItemDocument itemDocument = itemDocument();
        ObjectId referencedEntityId = new ObjectId("64b64c3f1f2d4a001234567a");
        SinergiaProperty weakReference = new SinergiaProperty();
        weakReference.setPropertyName("relatedDocuments");
        weakReference.setType(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
        weakReference.setEntityReferenceList(new ArrayList<>(List.of(
                new Reference(referencedEntityId, "Documento", null, null, null))));
        SinergiaEntity entity = entity();
        entity.setProperties(new ArrayList<>(List.of(weakReference)));
        LinkedHashMap<String, Object> relatedValue = new LinkedHashMap<>();
        relatedValue.put("itemId", "64b64c3f1f2d4a001234567b");
        itemDocument.getData().put("relatedDocuments", new ArrayList<>(List.of(relatedValue)));
        SinergiaEntity referencedEntity = entity();
        referencedEntity.setEntityName("Documento");

        when(mongoDbOutputPort.findById(
                eq(ITEM_ID), eq(TENANT_ID), eq(COLLECTION_NAME + "Instances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
        when(sinergiaEntityUseCase.findById(eq(ENTITY_ID), eq(TENANT_ID))).thenReturn(entity);
        when(sinergiaEntityUseCase.findById(eq(referencedEntityId), eq(TENANT_ID))).thenReturn(referencedEntity);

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
        itemDocument.setSinergiaEntityModelId(ENTITY_ID);
        itemDocument.setData(new LinkedHashMap<>());
        return itemDocument;
    }

    private SinergiaEntity entity() {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setProperties(new ArrayList<>());
        return entity;
    }
}