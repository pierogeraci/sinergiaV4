package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.ItemUseCase;
import it.hndigee.zoonengine.application.inputport.ItemValidationUseCase;
import it.hndigee.zoonengine.application.inputport.ProfileManagementInterface;
import it.hndigee.zoonengine.application.inputport.RoleManagementInterface;
import it.hndigee.zoonengine.application.inputport.RuleUseCase;
import it.hndigee.zoonengine.application.inputport.UserManagementInterface;
import it.hndigee.zoonengine.application.inputport.ZoonApplicationRoleUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonPolicyUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonWorkflowUseCase;
import it.hndigee.zoonengine.application.outputport.CommunicationOutputPort;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.application.service.GroupServiceTXFacade;
import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.infrastructure.mapper.ItemDocumentMapper;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ItemDocument;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ItemDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * I preferiti sono per-profilo: sul documento condiviso vive la lista dei riferimenti ai profili
 * che hanno marcato l'item, mentre al chiamante viene esposto solo il flag "0"/"1" del proprio
 * profilo. {@code updateItem} riscrive il documento con quanto arriva dal chiamante, quindi senza
 * protezione un aggiornamento qualsiasi sostituirebbe la lista con quel flag, cancellando i
 * preferiti di tutti gli altri utenti.
 */
class ZoonSDKServiceUpdateItemTest {

    private static final String TENANT_ID = "mockTenantId";
    private static final String ENTITY_NAME = "Documento";
    private static final String COLLECTION_NAME = ENTITY_NAME + "Instances";

    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private ZoonSDKService service;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        mongoDbOutputPort = mock(MongoDbOutputPort.class);
        service = new ZoonSDKService(
                mock(ZoonWorkflowUseCase.class),
                mongoDbOutputPort,
                new ItemDocumentMapper(),
                mock(CommunicationOutputPort.class),
                mock(UserManagementInterface.class),
                mock(GroupServiceTXFacade.class),
                mock(RoleManagementInterface.class),
                mock(ZoonApplicationRoleUseCase.class),
                mock(RuleUseCase.class),
                mock(ZoonEntityUseCase.class),
                mock(ProfileManagementInterface.class),
                mock(ZoonPolicyUseCase.class),
                mock(ItemValidationUseCase.class),
                mock(ItemUseCase.class));
    }

    private Item item(ObjectId itemId, Object favorite) {
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("entityName", ENTITY_NAME);
        data.put("itemId", itemId.toHexString());
        data.put("favorite", favorite);
        data.put("descrizione", "campo modificato dalla regola");
        ItemDTO itemDTO = new ItemDTO();
        itemDTO.setData(data);
        Item item = new Item(itemDTO);
        item.setContexVariable(TENANT_ID, null, null, Map.of("currentUser", "mockUser"));
        return item;
    }

    private ItemDocument persistedDocument(ObjectId itemId, Object favorite) {
        ItemDocument persisted = new ItemDocument();
        persisted.setId(itemId);
        persisted.setType("entity");
        persisted.getData().put("entityName", ENTITY_NAME);
        persisted.getData().put("favorite", favorite);
        when(mongoDbOutputPort.findById(eq(itemId), eq(TENANT_ID), eq(COLLECTION_NAME), eq(ItemDocument.class)))
                .thenReturn(Optional.of(persisted));
        return persisted;
    }

    private ItemDocument upsertedDocument() {
        ArgumentCaptor<ItemDocument> captor = ArgumentCaptor.forClass(ItemDocument.class);
        verify(mongoDbOutputPort).upsert(captor.capture(), any(), anyString());
        return captor.getValue();
    }

    @Test
    @DisplayName("updateItem: la lista dei profili preferiti non viene sostituita dal flag del chiamante")
    void should_keep_the_stored_favorite_list() {
        ObjectId itemId = new ObjectId();
        List<Map<String, Object>> storedFavorites = List.of(
                Map.of("itemId", "profileA", "entityName", "profile"),
                Map.of("itemId", "profileB", "entityName", "profile"));
        persistedDocument(itemId, storedFavorites);

        service.updateItem(item(itemId, "1"));

        ItemDocument upserted = upsertedDocument();
        assertThat(upserted.getData().get("favorite")).isEqualTo(storedFavorites);
        assertThat(upserted.getData().get("descrizione")).isEqualTo("campo modificato dalla regola");
    }

    @Test
    @DisplayName("updateItem: un item senza preferiti non ne acquisisce dal payload del chiamante")
    void should_keep_the_stored_scalar_when_no_profile_marked_the_item() {
        ObjectId itemId = new ObjectId();
        persistedDocument(itemId, "0");

        service.updateItem(item(itemId, "1"));

        assertThat(upsertedDocument().getData().get("favorite")).isEqualTo("0");
    }
}
