package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ActionUseCase;
import it.csa.sinergia.engine.application.inputport.FileUseCase;
import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbFileManagementOutputPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.exception.ItemValidationException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.utils.FileDigests;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import com.mongodb.client.gridfs.model.GridFSFile;
import org.bson.BsonObjectId;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import java.io.ByteArrayInputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * L'acquisizione esterna passa dalla stessa bozza e dalla stessa azione Salva del Client: questi
 * test fissano il contratto (chiavi scartate, duplicati, esito senza workflow, verifica del file).
 */
class ExternalIntakeServiceTest {

    private static final String TENANT = "master";
    private static final String ENTITY = "document";
    private static final String KEY = "id_documento";
    private static final String CONTENT = "AssetDocument";
    private static final ExternalIntakeService.FileExpectation EXPECT =
            new ExternalIntakeService.FileExpectation("dimensione_byte", "hash", "hash_algoritmo");

    private SinergiaEntityUseCase entities;
    private ItemUseCase items;
    private ActionUseCase actions;
    private MongoDbOutputPort<ItemDocument> mongo;
    private FileUseCase files;
    private MongoDbFileManagementOutputPort<?> fileStore;
    private ExternalIntakeService service;
    private final Map<String, Object> user = Map.of("currentProfile", "p1", "currentUser", "svc");

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() throws Exception {
        entities = mock(SinergiaEntityUseCase.class);
        items = mock(ItemUseCase.class);
        actions = mock(ActionUseCase.class);
        mongo = mock(MongoDbOutputPort.class);
        files = mock(FileUseCase.class);
        fileStore = mock(MongoDbFileManagementOutputPort.class);
        service = new ExternalIntakeService(entities, items, actions, mongo, files, fileStore);
        when(entities.findByNameLastVersion(ENTITY, TENANT)).thenReturn(entity());
        when(entities.findByNameLastVersionAnyStatus(CONTENT, TENANT)).thenReturn(contentEntity());
        when(items.getNewEntityCustom(eq(ENTITY), any(), any(), any(), any(), eq(TENANT), any())).thenAnswer(i -> draft());
    }

    // ---- creazione ----

    @Test
    void createDiscardsUnknownKeysAndSavesThroughTheSaveAction() throws Exception {
        ItemDocument created = persisted(new ObjectId(), started());
        when(mongo.findDocumentListByFieldEqualsTo("data.id_documento", "D-1", TENANT, "documentInstances", ItemDocument.class))
                .thenReturn(List.of(), List.of(created));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(KEY, "D-1");
        payload.put("dimensione_byte", 42);
        payload.put("sconosciuto", "x");
        payload.put("creationUser", "intruso");
        Map<String, Object> result = service.create(ENTITY, KEY, payload, TENANT, user);

        assertEquals("CREATED", result.get("outcome"));
        assertEquals(created.getId().toHexString(), result.get("itemId"));
        assertEquals(List.of("sconosciuto", "creationUser"), result.get("discardedKeys"));
        ArgumentCaptor<Item> item = ArgumentCaptor.forClass(Item.class);
        verify(actions).executeSingleAction(eq("acSave"), item.capture());
        assertEquals("D-1", item.getValue().getData().get(KEY));
        assertEquals("42", item.getValue().getData().get("dimensione_byte"));
        assertFalse(item.getValue().getData().containsKey("sconosciuto"));
        assertEquals(Boolean.TRUE, ((Map<?, ?>) result.get("workflow")).get("started"));
    }

    @Test
    void createRejectsAnExistingKeyWithoutSaving() throws Exception {
        ObjectId existing = new ObjectId();
        when(mongo.findDocumentListByFieldEqualsTo(eq("data.id_documento"), eq("D-1"), eq(TENANT), anyString(), eq(ItemDocument.class)))
                .thenReturn(List.of(persisted(existing, null)));

        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> service.create(ENTITY, KEY, Map.of(KEY, "D-1"), TENANT, user));
        assertEquals(409, ex.getStatus());
        assertEquals("ITEM_ALREADY_EXISTS", ex.getCode());
        assertEquals(List.of(existing.toHexString()), ex.getDetails().get("itemIds"));
        verify(actions, never()).executeSingleAction(anyString(), any());
    }

    @Test
    void createRejectsStructuredValues() {
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> service.create(ENTITY, KEY, Map.of(KEY, "D-1", "hash", Map.of("a", 1)), TENANT, user));
        assertEquals(400, ex.getStatus());
        assertEquals("INVALID_FIELD_VALUES", ex.getCode());
    }

    @Test
    void createRequiresTheKey() {
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> service.create(ENTITY, KEY, Map.of("hash", "x"), TENANT, user));
        assertEquals("KEY_VALUE_REQUIRED", ex.getCode());
    }

    @Test
    void createRejectsFieldsTheProfileCannotWrite() {
        when(items.getNewEntityCustom(eq(ENTITY), any(), any(), any(), any(), eq(TENANT), any())).thenAnswer(i -> {
            ItemDTO draft = draft();
            draft.getPermissions().getWritable().remove("hash");
            return draft;
        });
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> service.create(ENTITY, KEY, Map.of(KEY, "D-1", "hash", "abc"), TENANT, user));
        assertEquals(403, ex.getStatus());
        assertEquals(List.of("hash"), ex.getDetails().get("fields"));
    }

    @Test
    void createWithoutSaveActionForTheProfileIsForbidden() {
        when(items.getNewEntityCustom(eq(ENTITY), any(), any(), any(), any(), eq(TENANT), any())).thenAnswer(i -> {
            ItemDTO draft = draft();
            draft.setActions(new ArrayList<>());
            return draft;
        });
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> service.create(ENTITY, KEY, Map.of(KEY, "D-1"), TENANT, user));
        assertEquals(403, ex.getStatus());
        assertEquals("CREATE_NOT_PERMITTED", ex.getCode());
    }

    @Test
    void workflowFailureAfterPersistenceKeepsTheItemAndSaysSo() throws Exception {
        ItemDocument created = persisted(new ObjectId(), null);
        when(mongo.findDocumentListByFieldEqualsTo(anyString(), any(), anyString(), anyString(), eq(ItemDocument.class)))
                .thenReturn(List.of(), List.of(created));
        when(actions.executeSingleAction(anyString(), any())).thenThrow(new IllegalStateException("kie down"));

        Map<String, Object> result = service.create(ENTITY, KEY, Map.of(KEY, "D-1"), TENANT, user);
        assertEquals("CREATED_WITHOUT_WORKFLOW", result.get("outcome"));
        Map<?, ?> workflow = (Map<?, ?>) result.get("workflow");
        assertEquals(Boolean.FALSE, workflow.get("started"));
        assertEquals("WORKFLOW_START_FAILED", workflow.get("error"));
    }

    @Test
    void failureBeforePersistencePropagates() throws Exception {
        when(mongo.findDocumentListByFieldEqualsTo(anyString(), any(), anyString(), anyString(), eq(ItemDocument.class)))
                .thenReturn(List.of());
        ItemValidationException validation = new ItemValidationException(List.of("campo obbligatorio"), "VALIDATION");
        when(actions.executeSingleAction(anyString(), any())).thenThrow(validation);
        assertSame(validation, assertThrows(ItemValidationException.class,
                () -> service.create(ENTITY, KEY, Map.of(KEY, "D-1"), TENANT, user)));
    }

    // ---- file ----

    @Test
    void attachVerifiesSizeAndHash() {
        byte[] content = "contenuto".getBytes(StandardCharsets.UTF_8);
        stubDocument(declared(content.length + 1, hex(content), "SHA-256"));
        assertEquals("FILE_SIZE_MISMATCH", attachError(content).getCode());

        stubDocument(declared(content.length, hex("altro".getBytes(StandardCharsets.UTF_8)), "sha256"));
        assertEquals("FILE_HASH_MISMATCH", attachError(content).getCode());

        stubDocument(declared(content.length, null, "SHA-256"));
        assertEquals("ITEM_FILE_HASH_MISSING", attachError(content).getCode());

        stubDocument(declared(content.length, hex(content), "CRC32"));
        assertEquals("UNSUPPORTED_HASH_ALGORITHM", attachError(content).getCode());
        verifyNoInteractions(files);
    }

    @Test
    void attachUnknownKeyIsNotFound() {
        when(mongo.findDocumentListByFieldEqualsTo(anyString(), any(), anyString(), anyString(), eq(ItemDocument.class)))
                .thenReturn(List.of());
        IntakeRejectedException ex = attachError("x".getBytes(StandardCharsets.UTF_8));
        assertEquals(404, ex.getStatus());
    }

    @Test
    @SuppressWarnings("unchecked")
    void attachAppendsAPendingAssetAndSavesTheExistingItem() throws Exception {
        byte[] content = "contenuto".getBytes(StandardCharsets.UTF_8);
        LinkedHashMap<String, Object> data = declared(content.length, Base64.getEncoder().encodeToString(
                FileDigests.digest(content, "SHA-256")), "SHA-256");
        LinkedHashMap<String, Object> previous = new LinkedHashMap<>(Map.of("titolo", "vecchio.pdf"));
        LinkedHashMap<String, Object> entry = new LinkedHashMap<>(Map.of("entityName", CONTENT,
                "assetList", new ArrayList<>(List.of(previous))));
        data.put("sinergiaFileAsset", new LinkedHashMap<>(Map.of(CONTENT, entry)));
        ItemDocument document = stubDocument(data);
        when(items.getEffectiveItemPermissions(anyString(), eq(TENANT), eq("documentInstances"), any()))
                .thenReturn(permissions());
        String fileId = new ObjectId().toHexString();
        when(files.uploadFile(any())).thenReturn(uploaded(fileId));

        Map<String, Object> result = service.attachFile(ENTITY, KEY, "D-1", CONTENT, "titolo", EXPECT,
                "C:\\temp\\nuovo.pdf", content, TENANT, user);

        assertEquals("FILE_ATTACHED", result.get("outcome"));
        assertEquals(fileId, result.get("assetId"));
        ArgumentCaptor<Item> item = ArgumentCaptor.forClass(Item.class);
        verify(actions).executeSingleAction(eq("acSave"), item.capture());
        assertEquals(document.getId(), item.getValue().getId());
        Map<String, Object> saved = (Map<String, Object>) ((Map<String, Object>) item.getValue().getData()
                .get("sinergiaFileAsset")).get(CONTENT);
        List<Object> list = (List<Object>) saved.get("assetList");
        assertEquals(2, list.size());
        Map<String, Object> added = (Map<String, Object>) list.get(1);
        assertEquals("nuovo.pdf", added.get("titolo"));
        assertTrue(added.get("modifyForServer") instanceof LinkedHashMap);
        assertFalse(((Map<?, ?>) ((Map<?, ?>) added.get("modifyForServer")).get("upload")).containsKey("tempFile"));
        verify(fileStore, never()).deleteFileById(any(), anyString());
    }

    @Test
    void attachRemovesTheUploadWhenSaveFails() throws Exception {
        byte[] content = "contenuto".getBytes(StandardCharsets.UTF_8);
        stubDocument(declared(content.length, hex(content), "SHA-256"));
        when(items.getEffectiveItemPermissions(anyString(), eq(TENANT), anyString(), any())).thenReturn(permissions());
        String fileId = new ObjectId().toHexString();
        when(files.uploadFile(any())).thenReturn(uploaded(fileId));
        when(actions.executeSingleAction(anyString(), any())).thenThrow(new IllegalStateException("boom"));

        assertThrows(IllegalStateException.class, () -> service.attachFile(ENTITY, KEY, "D-1", CONTENT, "titolo",
                EXPECT, "nuovo.pdf", content, TENANT, user));
        verify(fileStore).deleteFileById(new ObjectId(fileId), TENANT);
    }

    @Test
    void attachRequiresAddPermissionOnTheContent() {
        byte[] content = "contenuto".getBytes(StandardCharsets.UTF_8);
        stubDocument(declared(content.length, hex(content), "SHA-256"));
        when(items.getEffectiveItemPermissions(anyString(), eq(TENANT), anyString(), any()))
                .thenReturn(new ItemPermissionsDTO());
        IntakeRejectedException ex = attachError(content);
        assertEquals(403, ex.getStatus());
        assertEquals("CONTENT_NOT_ADDABLE", ex.getCode());
        verifyNoInteractions(files);
    }

    @Test
    void fileNamesLoseTheirPath() {
        assertEquals("a.pdf", ExternalIntakeService.safeFileName("../../etc/a.pdf"));
        assertThrows(IntakeRejectedException.class, () -> ExternalIntakeService.safeFileName("dir/"));
        assertThrows(IntakeRejectedException.class, () -> ExternalIntakeService.safeFileName("a\nb"));
    }

    // ---- supporto ----

    // ---- lettura e download ----

    private static final String ASSET = new ObjectId().toHexString();

    @Test
    void readReturnsOnlyVisibleFieldsAndTheLatestVersionOfEachAsset() throws Exception {
        stubReadable(visibleItem(List.of(KEY, "hash", CONTENT)));
        GridFsResource v2 = stored("v2.pdf", "nuovo".getBytes(StandardCharsets.UTF_8), "2.0", null);
        when(fileStore.getMaxVersionFileByItemId(ASSET, TENANT)).thenReturn(Optional.of(v2));

        Map<String, Object> result = service.read(ENTITY, KEY, " D-1 ", CONTENT, TENANT, user);

        assertEquals("DOCUMENT", result.get("outcome"));
        assertEquals(Map.of(KEY, "D-1", "hash", "abc"), result.get("data"));
        List<?> assets = (List<?>) result.get("assets");
        assertEquals(1, assets.size());
        Map<?, ?> asset = (Map<?, ?>) assets.get(0);
        assertEquals(ASSET, asset.get("assetId"));
        assertEquals("v2.pdf", asset.get("fileName"));
        assertEquals(5L, asset.get("size"));
        assertEquals("2.0", asset.get("version"));
    }

    @Test
    void readHidesAssetsWhenTheContentIsNotVisible() throws Exception {
        stubReadable(visibleItem(List.of(KEY)));
        Map<String, Object> result = service.read(ENTITY, KEY, "D-1", CONTENT, TENANT, user);
        assertEquals(List.of(), result.get("assets"));
        assertEquals(Map.of(KEY, "D-1"), result.get("data"));
    }

    @Test
    void anItemTheProfileCannotSeeIsNotFound() throws Exception {
        stubReadable(null);
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> service.read(ENTITY, KEY, "D-1", CONTENT, TENANT, user));
        assertEquals(404, ex.getStatus());
        assertEquals("ITEM_NOT_FOUND", ex.getCode());
    }

    @Test
    void anItemWithoutAnyVisibleFieldOrContentIsNotFound() throws Exception {
        // L'ACE lascia trovare l'item ma le policy del profilo non mostrano nulla: stessa risposta di un item inesistente.
        stubReadable(visibleItem(List.of("creationUser")));
        IntakeRejectedException read = assertThrows(IntakeRejectedException.class,
                () -> service.read(ENTITY, KEY, "D-1", CONTENT, TENANT, user));
        assertEquals(404, read.getStatus());
        assertEquals("ITEM_NOT_FOUND", read.getCode());
        IntakeRejectedException download = assertThrows(IntakeRejectedException.class,
                () -> service.download(ENTITY, KEY, "D-1", CONTENT, ASSET, 1000, TENANT, user));
        assertEquals("ITEM_NOT_FOUND", download.getCode());
    }

    @Test
    void readOfAnUnknownKeyIsNotFoundAndDuplicatesAreAmbiguous() {
        when(mongo.findDocumentListByFieldEqualsTo(eq("data.id_documento"), eq("X"), eq(TENANT), anyString(), eq(ItemDocument.class)))
                .thenReturn(List.of());
        assertEquals("ITEM_NOT_FOUND", assertThrows(IntakeRejectedException.class,
                () -> service.read(ENTITY, KEY, "X", CONTENT, TENANT, user)).getCode());
        when(mongo.findDocumentListByFieldEqualsTo(eq("data.id_documento"), eq("Y"), eq(TENANT), anyString(), eq(ItemDocument.class)))
                .thenReturn(List.of(persisted(new ObjectId(), null), persisted(new ObjectId(), null)));
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> service.read(ENTITY, KEY, "Y", CONTENT, TENANT, user));
        assertEquals(409, ex.getStatus());
        assertEquals("AMBIGUOUS_ITEM", ex.getCode());
    }

    @Test
    void downloadServesTheLatestVersionNotTheOriginalFile() throws Exception {
        stubReadable(visibleItem(List.of(KEY, CONTENT)));
        byte[] latest = "versione 2".getBytes(StandardCharsets.UTF_8);
        GridFsResource v2 = stored("v2.pdf", latest, "2.0", null);
        when(fileStore.getMaxVersionFileByItemId(ASSET, TENANT)).thenReturn(Optional.of(v2));

        ExternalIntakeService.DownloadedFile file = service.download(ENTITY, KEY, "D-1", CONTENT, ASSET, 1000, TENANT, user);

        assertArrayEquals(latest, file.content());
        assertEquals("v2.pdf", file.fileName());
        verify(fileStore, never()).getFileById(any(), anyString());
    }

    @Test
    void downloadFallsBackToTheLegacyFileButNotToADeletedOne() throws Exception {
        stubReadable(visibleItem(List.of(KEY, CONTENT)));
        when(fileStore.getMaxVersionFileByItemId(ASSET, TENANT)).thenReturn(Optional.empty());
        byte[] legacy = "legacy".getBytes(StandardCharsets.UTF_8);
        GridFsResource original = stored("orig.pdf", legacy, null, null);
        doReturn(Optional.of(original)).when(fileStore).getFileById(new ObjectId(ASSET), TENANT);
        assertArrayEquals(legacy, service.download(ENTITY, KEY, "D-1", CONTENT, ASSET, 1000, TENANT, user).content());

        GridFsResource deleted = stored("orig.pdf", legacy, null, new Date());
        doReturn(Optional.of(deleted)).when(fileStore).getFileById(new ObjectId(ASSET), TENANT);
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> service.download(ENTITY, KEY, "D-1", CONTENT, ASSET, 1000, TENANT, user));
        assertEquals("ASSET_NOT_FOUND", ex.getCode());
    }

    @Test
    void downloadRejectsFilesOfOtherItemsAndInvisibleContents() throws Exception {
        stubReadable(visibleItem(List.of(KEY, CONTENT)));
        String other = new ObjectId().toHexString();
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> service.download(ENTITY, KEY, "D-1", CONTENT, other, 1000, TENANT, user));
        assertEquals(404, ex.getStatus());
        assertEquals("ASSET_NOT_FOUND", ex.getCode());
        verify(fileStore, never()).getMaxVersionFileByItemId(eq(other), anyString());
        verify(fileStore, never()).getFileById(eq(new ObjectId(other)), anyString());

        clearInvocations(fileStore);
        stubReadable(visibleItem(List.of(KEY)));
        assertEquals("ASSET_NOT_FOUND", assertThrows(IntakeRejectedException.class,
                () -> service.download(ENTITY, KEY, "D-1", CONTENT, ASSET, 1000, TENANT, user)).getCode());
        verifyNoInteractions(fileStore);
    }

    @Test
    void downloadAboveTheLimitIsRejectedWithoutReadingTheFile() throws Exception {
        stubReadable(visibleItem(List.of(KEY, CONTENT)));
        GridFsResource big = stored("big.pdf", new byte[10], "1.0", null);
        when(fileStore.getMaxVersionFileByItemId(ASSET, TENANT)).thenReturn(Optional.of(big));
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> service.download(ENTITY, KEY, "D-1", CONTENT, ASSET, 9, TENANT, user));
        assertEquals(413, ex.getStatus());
        assertEquals("FILE_TOO_LARGE", ex.getCode());
        verify(big, never()).getInputStream();
    }

    @Test
    void unreadableVersionsAreAnExplicitError() throws Exception {
        stubReadable(visibleItem(List.of(KEY, CONTENT)));
        when(fileStore.getMaxVersionFileByItemId(ASSET, TENANT)).thenThrow(new NullPointerException());
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> service.download(ENTITY, KEY, "D-1", CONTENT, ASSET, 1000, TENANT, user));
        assertEquals(409, ex.getStatus());
        assertEquals("ASSET_VERSION_UNRESOLVABLE", ex.getCode());
    }

    private void stubReadable(ItemDTO visible) throws Exception {
        ObjectId id = new ObjectId();
        when(mongo.findDocumentListByFieldEqualsTo(eq("data.id_documento"), eq("D-1"), eq(TENANT), anyString(), eq(ItemDocument.class)))
                .thenReturn(List.of(persisted(id, null)));
        when(items.search(any(), eq(TENANT), eq(user))).thenReturn(visible == null ? List.of() : List.of(visible));
    }

    private static ItemDTO visibleItem(List<String> visible) {
        ItemDTO dto = new ItemDTO();
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put(KEY, "D-1");
        data.put("hash", "abc");
        data.put("dimensione_byte", "5");
        data.put("creationUser", "admin");
        LinkedHashMap<String, Object> resources = new LinkedHashMap<>();
        resources.put("originalFilename", "v1.pdf");
        resources.put("fileSize", 3L);
        LinkedHashMap<String, Object> asset = new LinkedHashMap<>();
        asset.put("jcrUUID", ASSET);
        asset.put("resources", resources);
        data.put("sinergiaFileAsset", Map.of(CONTENT, Map.of("assetList", List.of(asset))));
        dto.setData(data);
        ItemPermissionsDTO permissions = new ItemPermissionsDTO();
        visible.forEach(permissions::addVisible);
        dto.setPermissions(permissions);
        return dto;
    }

    private static GridFsResource stored(String name, byte[] content, String version, Date endDate) throws Exception {
        Document metadata = new Document("version", version).append("endDate", endDate);
        GridFSFile file = new GridFSFile(new BsonObjectId(new ObjectId()), name, content.length, 255, new Date(), metadata);
        GridFsResource resource = mock(GridFsResource.class);
        when(resource.getGridFSFile()).thenReturn(file);
        when(resource.getFilename()).thenReturn(name);
        when(resource.getInputStream()).thenAnswer(i -> new ByteArrayInputStream(content));
        return resource;
    }

    private IntakeRejectedException attachError(byte[] content) {
        return assertThrows(IntakeRejectedException.class, () -> service.attachFile(ENTITY, KEY, "D-1", CONTENT,
                "titolo", EXPECT, "nuovo.pdf", content, TENANT, user));
    }

    private ItemDocument stubDocument(LinkedHashMap<String, Object> data) {
        ItemDocument document = persisted(new ObjectId(), started());
        document.setData(data);
        when(mongo.findDocumentListByFieldEqualsTo("data.id_documento", "D-1", TENANT, "documentInstances", ItemDocument.class))
                .thenReturn(List.of(document));
        return document;
    }

    private static LinkedHashMap<String, Object> declared(long size, String hash, String algorithm) {
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("entityName", ENTITY);
        data.put(KEY, "D-1");
        data.put("dimensione_byte", String.valueOf(size));
        data.put("hash", hash);
        data.put("hash_algoritmo", algorithm);
        return data;
    }

    private static String hex(byte[] content) {
        StringBuilder out = new StringBuilder();
        for (byte b : FileDigests.digest(content, "SHA-256")) out.append(String.format("%02x", b & 255));
        return out.toString();
    }

    private static LinkedHashMap<String, Object> uploaded(String fileId) {
        LinkedHashMap<String, Object> upload = new LinkedHashMap<>(Map.of("Id", fileId, "tempFile", "stream"));
        LinkedHashMap<String, Object> resources = new LinkedHashMap<>(Map.of("Id", fileId));
        return new LinkedHashMap<>(Map.of("upload", upload, "resources", resources));
    }

    private static ItemPermissionsDTO permissions() {
        ItemPermissionsDTO permissions = new ItemPermissionsDTO();
        permissions.addAddable(CONTENT);
        return permissions;
    }

    private static TaskSummaryDocument started() {
        TaskSummaryDocument summary = new TaskSummaryDocument();
        summary.setProcessInstanceId(7L);
        summary.setStatus("Completed");
        summary.setName("Process End");
        return summary;
    }

    private static ItemDocument persisted(ObjectId id, TaskSummaryDocument summary) {
        ItemDocument document = new ItemDocument();
        document.setId(id);
        document.setTaskSummary(summary);
        document.setContainerId("c1");
        document.setProcessId("p1");
        return document;
    }

    private static ItemDTO draft() {
        ItemDTO draft = new ItemDTO();
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("entityName", ENTITY);
        data.put("itemId", null);
        data.put(KEY, null);
        draft.setData(data);
        ItemPermissionsDTO permissions = new ItemPermissionsDTO();
        for (String name : List.of(KEY, "dimensione_byte", "hash", "hash_algoritmo")) permissions.addWritable(name);
        draft.setPermissions(permissions);
        ItemActionDTO save = new ItemActionDTO();
        save.setName("acSave");
        save.setActionType("Salva");
        ItemActionDTO delete = new ItemActionDTO();
        delete.setName("acDelete");
        delete.setActionType("Elimina");
        draft.setActions(new ArrayList<>(List.of(delete, save)));
        return draft;
    }

    private static SinergiaEntity entity() {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY);
        entity.setCreatable(true);
        ArrayList<SinergiaProperty> properties = new ArrayList<>();
        for (String name : List.of(KEY, "dimensione_byte", "hash", "hash_algoritmo")) properties.add(property(name));
        entity.setProperties(properties);
        SinergiaContent content = new SinergiaContent();
        Reference reference = new Reference();
        reference.setName(CONTENT);
        content.setContent(reference);
        content.setMultiple(true);
        content.setLabel(new Multilingual("File"));
        entity.setContents(new ArrayList<>(List.of(content)));
        SinergiaAction save = new SinergiaAction();
        save.setName("acSave");
        save.setType(SinergiaAction.ZoonActionType.SALVA);
        entity.setActions(new ArrayList<>(List.of(save)));
        return entity;
    }

    private static SinergiaEntity contentEntity() {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(CONTENT);
        entity.setProperties(new ArrayList<>(List.of(property("titolo"))));
        return entity;
    }

    private static SinergiaProperty property(String name) {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName(name);
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        return property;
    }
}
