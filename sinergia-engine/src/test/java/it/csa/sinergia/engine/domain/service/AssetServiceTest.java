package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.inputport.Workflow2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.WorkflowEngineOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.infrastructure.idm.KcTestUtil;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbFileManagementAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import org.assertj.core.api.Assertions;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.kie.api.KieServices;
import org.kie.api.builder.ReleaseId;
import org.kie.server.api.marshalling.MarshallingFormat;
import org.kie.server.api.model.KieContainerResource;
import org.kie.server.api.model.ServiceResponse;
import org.kie.server.api.model.definition.NodeDefinition;
import org.kie.server.client.KieServicesClient;
import org.kie.server.client.KieServicesConfiguration;
import org.kie.server.client.KieServicesFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.util.ResourceUtils;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.time.Duration;
import java.util.*;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.domain.utils.ConstResponse.*;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_PROFILE;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_USER;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.KIE_SERVER_CONFIG_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;
import static org.assertj.core.api.Assertions.assertThat;

@Slf4j
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AssetServiceTest extends TestContainersManager {

    private static final String TENANT_ID = "SinergiaTenantTest";
    private static final String CONTAINER_ID = "holiday_1.0";
    private static final String PROCESS_ID = "SinergiaPOC.HolidayReq";
    private static final String ENTITY_NAME = "AssetTestEntity";
    private static final String COLLECTION_NAME = "AssetTestEntityInstances";
    /** Entità marcata come documento/asset (sinergiaDoc): i suoi contenuti compaiono nella lista asset. */
    private static final String ASSET_ENTITY_NAME = "AssetTestFileEntity";
    /** Entità di nota: embedded nello stesso sinergiaFileAsset ma esclusa dalla lista asset. */
    private static final String NOTE_ENTITY_NAME = "AssetTestNoteEntity";
    private static final String PREFERRED_USERNAME = "preferred_username";
    public static final String currentUser = "testUser";

    private ObjectId sinergiaEntityModelId = null;

    @Value("${sinergia.engine.config.workflow.admin-user-id}")
    private String USER_ADMIN_ID;

    @Autowired
    private MongoDbAdapter<ItemDocument> mongoDbAdapter;

    @Autowired
    private MongoDbAdapter<JbpmServerConfigDocument> jbpmServerConfigDocumentAdapter;

    @Autowired
    MongoDbFileManagementAdapter mongoDbFileManagementAdapter;

    @Autowired
    private SinergiaSDKService sinergiaSDKService;

    @Autowired
    private SinergiaEntityService sinergiaEntityService;

    @Autowired
    private AssetService assetService;

    @Autowired
    FileService fileService;

    @Autowired
    Property2EntityService property2EntityService;

    @Value("${keycloak.username-claim-name}")
    private String usernameClaimName;

    @Autowired
    private Workflow2EntityUseCase workflow2EntityUseCase;

    @Autowired
    private ProfileManagementInterface profileManagementInterface;

    @Autowired
    JwtDecoder jwtDecoder;

    @Autowired
    SecurityUtils securityUtils;

    @Autowired
    private WorkflowEngineOutputPort workflowEngineOutput;

    SinergiaProfileModel zoonProfile = null;

    KieServicesClient kieClient;

    // ============= BUILDER INNER CLASSES =============

    private class ItemBuilder {
        private final Item item;
        private final ItemDTO itemDTO;
        private final LinkedHashMap<String, Object> data;
        private final ItemPermissionsDTO permissions;

        ItemBuilder() {
            this.item = new Item();
            this.itemDTO = new ItemDTO();
            this.data = new LinkedHashMap<>();
            this.permissions = new ItemPermissionsDTO();

            item.setContainerId(CONTAINER_ID);
            item.setProcessId(PROCESS_ID);
            item.setTenantId(TENANT_ID);
            itemDTO.setType("sinergiaDoc");

            setupDefaultPermissions();
        }

        private void setupDefaultPermissions() {
            List<ItemActionDTO> actions = new ArrayList<>();
            ItemActionDTO itemAction = new ItemActionDTO();
            itemAction.setActionType("at1");
            actions.add(itemAction);
            permissions.addAddable("addable");
            itemDTO.setActions(actions);

            LinkedHashMap<String, List<String>> requiredAsset = new LinkedHashMap<>();
            List<String> assetList = new ArrayList<>();
            assetList.add("exemple1");
            assetList.add("exemple2");
            requiredAsset.put("key1", assetList);
            itemDTO.setRequiredAsset(requiredAsset);
        }

        ItemBuilder withEntityName(String entityName) {
            data.put(PROPERTY_ENTITY_NAME, entityName);
            return this;
        }

        ItemBuilder withResources(LinkedHashMap<String, Object> resources) {
            data.put(RESOURCES, resources);
            return this;
        }

        ItemBuilder withData(String key, Object value) {
            data.put(key, value);
            return this;
        }

        ItemBuilder withCurrentUser(String username) {
            item.setCurrentUserInfo(Map.of(PREFERRED_USERNAME, username));
            return this;
        }

        ItemBuilder addUserInfoEntry(String key, Object value) {
            Map<String, Object> currentUserInfo = item.getCurrentUserInfo();
            if (currentUserInfo == null) {
                currentUserInfo = new HashMap<>();
            } else {
                currentUserInfo = new HashMap<>(currentUserInfo);
            }
            currentUserInfo.put(key, value);
            item.setCurrentUserInfo(currentUserInfo);
            return this;
        }

        ItemBuilder withLockedState(boolean locked) {
            data.put(PROPERTY_LOCKED, locked);
            return this;
        }

        Item build() {
            itemDTO.setData(data);
            itemDTO.setPermissions(permissions);
            item.setItemDTO(itemDTO);
            return item;
        }
    }

    private class FileModelBuilder {
        private final FileModel fileModel;

        FileModelBuilder(File file, String fileType) throws FileNotFoundException {
            fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType(fileType);
            fileModel.setTenantId(TENANT_ID);
            fileModel.setDescription(fileType + " file");
        }

        FileModelBuilder withVersionNumber(String version) {
            fileModel.setVersionNumber(version);
            return this;
        }

        FileModelBuilder withItemId(String itemId) {
            fileModel.setItemId(itemId);
            return this;
        }

        FileModelBuilder withIncreaseType(String type) {
            fileModel.setIncreaseType(type);
            return this;
        }

        FileModelBuilder withFileName(String name) {
            fileModel.setFileName(name);
            return this;
        }

        FileModelBuilder withCreationProfile(String profileId) {
            fileModel.setCreationProfile(profileId);
            return this;
        }

        FileModel build() {
            return fileModel;
        }
    }

    private class ItemResourcesBuilder {
        private final LinkedHashMap<String, Object> resources;

        ItemResourcesBuilder(LinkedHashMap<String, Object> fileResources,
                             LinkedHashMap<String, Object> upload,
                             String fileName) {
            resources = new LinkedHashMap<>();
            resources.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, fileResources.get(PROPERTY_FILE_SIZE_USER_FRIENDLY));
            resources.put(PROPERTY_ORIGINAL_FILE_NAME, fileName);
            resources.put(PROPERTY_FILE_EXTENSION, fileResources.get(PROPERTY_FILE_EXTENSION));
            resources.put(MIME_TYPE, upload.get(MIME_TYPE));
            resources.put(PROPERTY_FILE_SIZE, fileResources.get(PROPERTY_FILE_SIZE));
            resources.put(PROPERTY_ENCODING, upload.get(CONTENT_TYPE));
            resources.put(PROPERTY_RESOURCES_ID, upload.get(ID));
            resources.put(PROPERTY_DESCRIPTION, null);
            resources.put(PROPERTY_EXTERNAL_LINK, null);
        }

        LinkedHashMap<String, Object> build() {
            return resources;
        }
    }

    // ============= HELPER METHODS =============

    private void authenticate() {
        String accessToken = KcTestUtil.obtainAccessToken(REALM, CLIENT_ID, TESTUSER, TESTPASSWORD, keycloak.getFirstMappedPort(), keycloak.getHost());
        KcTestUtil.authenticateWithAccessToken(jwtDecoder, accessToken);

        Jwt jwt = jwtDecoder.decode(accessToken);
        String username = jwt.getClaimAsString("preferred_username");
        if (username == null) {
            username = jwt.getSubject();
        }
        if (username == null) {
            username = "testuser";
        }

        JwtAuthenticationToken fixedAuth = new JwtAuthenticationToken(jwt, List.of(), username);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(fixedAuth);
        SecurityContextHolder.setContext(context);
    }

    private File getTextFileFromResource() {
        try {
            return ResourceUtils.getFile("classpath:test.txt");
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    private File getPdfFileFromResource() {
        try {
            return ResourceUtils.getFile("classpath:test.pdf");
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    private SinergiaProfileModel buildProfile(String userId, String roleId, String roleName, String name) {
        SinergiaProfileModel profile = new SinergiaProfileModel();
        profile.setId(new ObjectId());
        profile.setName(name);
        profile.setUserId(new ObjectId(userId));
        profile.setUserFullName("Test User");
        profile.setRoleId(new ObjectId(roleId));
        profile.setRoleName(roleName);
        profile.setLabel(name);
        profile.setEmail(name + "@test.com");
        return profile;
    }

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    private int getRandomInt() {
        String r = "" + getRandomIntChar() + getRandomIntChar() + getRandomIntChar() + getRandomIntChar()
                + getRandomIntChar() + getRandomIntChar() + getRandomIntChar() + getRandomIntChar();
        return Integer.valueOf(r).intValue();
    }

    private char getRandomIntChar() {
        Random random = new Random();
        String setOfCharacters = "1234567890";
        return setOfCharacters.charAt(random.nextInt(setOfCharacters.length()));
    }

    private String getRandomString() {
        return "T" + getRandomStringChar() + getRandomStringChar() + getRandomStringChar() + getRandomStringChar()
                + getRandomStringChar() + getRandomStringChar() + getRandomStringChar() + getRandomStringChar();
    }

    private char getRandomStringChar() {
        Random random = new Random();
        String setOfCharacters = "qwertyuiopasdfghjklzxcvbnm1234567890";
        return setOfCharacters.charAt(random.nextInt(setOfCharacters.length()));
    }

    private SinergiaProperty createBaseProperty(String name, ObjectId id) {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName(name);
        property.setId(id);
        property.setLabel(new Multilingual("Test Entity EN "));
        property.setPlaceholder(new Multilingual("Test Entity IT ", "Test Entity EN "));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.TEXTBOX);
        property.setFilters("filter1, filter2");
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setStringValue("value");
        return property;
    }

    private SinergiaEntity createBaseEntity(String entityName, ArrayList<SinergiaProperty> properties) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setProperties(properties);
        entity.setTenantId(TENANT_ID);
        entity.setCustom(false);
        entity.setLabelSingle(new Multilingual("Test Entity EN "));
        entity.setLabelMulti(new Multilingual("Test Entity EN "));
        entity.setEntityName(entityName);
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        return entity;
    }

    private SinergiaWorkflow createBaseWorkflow(String name, String label, SinergiaProcess process) {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setId(new ObjectId());
        workflow.setName(name);
        workflow.setLabel(label);
        workflow.setProcess(process);
        return workflow;
    }

    private Item createAndSaveTestItem(ItemBuilder builder) {
        return sinergiaSDKService.createItem(builder.build(), Map.of());
    }

    private LinkedHashMap<String, Object> uploadFileAndGetResponse(FileModel fileModel) {
        return fileService.uploadFile(fileModel);
    }

    private LinkedHashMap<String, Object> buildStandardResources(
            LinkedHashMap<String, Object> fileResources,
            LinkedHashMap<String, Object> upload,
            String fileName) {
        return new ItemResourcesBuilder(fileResources, upload, fileName).build();
    }

    // ============= SETUP =============

    @BeforeAll
    void setup() {
        authenticate();
        initWorkflow();

        String roleId = new ObjectId().toHexString();
        String userId = new ObjectId().toHexString();
        String roleName = "test-role";

        SinergiaProfileModel builtProfile = buildProfile(userId, roleId, roleName, "test-profile-assign-temp");
        zoonProfile = profileManagementInterface.createProfile(builtProfile, TENANT_ID, "username");
        //zoonProfile = profileManagementInterface.createProfile(builtProfile, TENANT_ID, "username");

        ObjectId idp1 = testId(getRandomInt());
        ObjectId idp2 = testId(getRandomInt());

        SinergiaProperty prop1 = createBaseProperty("name1", idp1);
        SinergiaProperty prop2 = createBaseProperty("name2", idp2);

        ArrayList<SinergiaProperty> entityProperties = new ArrayList<>(Arrays.asList(prop1, prop2));
        SinergiaEntity sinergiaEntity = createBaseEntity(ENTITY_NAME, entityProperties);

        SinergiaProcess zoonProcess = new SinergiaProcess();
        zoonProcess.setContainer("processContainer");
        zoonProcess.setId(testId(30));

        Optional<List<NodeDefinition>> processNodes = workflowEngineOutput.getProcessNodes(CONTAINER_ID, PROCESS_ID, TENANT_ID);


        List<SinergiaNode> zoonNodeList = new ArrayList<>();
        if(processNodes.isPresent()) {
            for (NodeDefinition nodeDef : processNodes.get()) {
                SinergiaNode zoonNode = new SinergiaNode();
                zoonNode.setId(new ObjectId());
                zoonNode.setJbpmId(nodeDef.getId().intValue());
                zoonNode.setLabel(new Multilingual("Test Node"));
                zoonNode.setPolicyId(new ObjectId());
                zoonNode.setPolicyName("Test Policy Name");
                zoonNode.setType(nodeDef.getType());
                zoonNode.setUniqueId(nodeDef.getUniqueId());
                zoonNode.setType(nodeDef.getType());
                zoonNodeList.add(zoonNode);

            }
        }

        zoonProcess.setNodes(zoonNodeList);

        SinergiaWorkflow zoonWorkflow = createBaseWorkflow("Test Workflow", "Test Workflow Label", zoonProcess);

        sinergiaEntity.setWorkflows( new ArrayList<>(Arrays.asList(zoonWorkflow)));
        sinergiaEntity.setDefaultWorkflowId(zoonWorkflow.getId());

        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setId(new ObjectId());
        workflow2Entity.setWorkflowId(zoonWorkflow.getId());
        workflow2Entity.setChildrenIds(new ArrayList<>());
        workflow2EntityUseCase.create(workflow2Entity, TENANT_ID, PREFERRED_USERNAME);

        Property2Entity property = new Property2Entity();
        property.setPropertyId(idp1);
        property2EntityService.save(property, TENANT_ID, currentUser);

        Property2Entity property2 = new Property2Entity();
        property2.setPropertyId(idp2);
        property2EntityService.save(property2, TENANT_ID, currentUser);

        SinergiaEntity savedEntity = sinergiaEntityService.create(sinergiaEntity, TENANT_ID, currentUser);
        sinergiaEntityModelId = savedEntity.getId();

        // La lista asset accetta solo contenuti la cui entità è marcata come documento/asset.
        // Servono quindi due definizioni distinte: una asset e una nota.
        // Entità in Bozza di proposito: la classificazione non dipende dalla pubblicazione e la
        // creazione di un'entità PUBLISHED richiederebbe un workflow, qui non necessario.
        SinergiaEntity assetEntity = createBaseEntity(ASSET_ENTITY_NAME, new ArrayList<>());
        assetEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        assetEntity.setSinergiaDoc(true);
        sinergiaEntityService.create(assetEntity, TENANT_ID, currentUser);

        SinergiaEntity noteEntity = createBaseEntity(NOTE_ENTITY_NAME, new ArrayList<>());
        noteEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        noteEntity.setSinergiaNote(true);
        sinergiaEntityService.create(noteEntity, TENANT_ID, currentUser);
    }

    // ============= TESTS =============

    @Test
    void uploadAssetNewVersion_OK() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response = uploadFileAndGetResponse(
                    new FileModelBuilder(file, "txt")
                            .withVersionNumber("1.0")
                            .build()
            );

            LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            LinkedHashMap<String, Object> resources = buildStandardResources(fileResources, upload, file.getName());

            Item save = createAndSaveTestItem(new ItemBuilder()
                    .withEntityName(ENTITY_NAME)
                    .withResources(resources)
                    .withCurrentUser("testUser")
                    .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())

            );

            assertThat(save).isNotNull();
            assertThat(save.getId()).isNotNull();

            mongoDbFileManagementAdapter.replaceMetadataFieldValue((ObjectId) upload.get(ID), "itemId", save.getId().toString(), TENANT_ID);

            Boolean respUpload = assetService.uploadAssetNewVersion(
                    new FileModelBuilder(file, "txt")
                            .withItemId(save.getId().toString())
                            .withIncreaseType("minor")
                            .withFileName("fileMinorName")
                            .build(),
                    COLLECTION_NAME
            );
            assertThat(respUpload).isTrue();

            Optional<ItemDocument> optionalItem = mongoDbAdapter.findById(save.getId(), TENANT_ID, save.getCollectionName(), ItemDocument.class);
            assertThat(optionalItem.isPresent());
            LinkedHashMap<String, Object> resourcesUpdated = (LinkedHashMap<String, Object>) optionalItem.get().getData().get(RESOURCES);
            assertThat(resourcesUpdated.get(PROPERTY_ORIGINAL_FILE_NAME)).isEqualTo("fileMinorName");
            ObjectId lastFileId = (ObjectId) resourcesUpdated.get(PROPERTY_RESOURCES_ID);
            assertThat(lastFileId).isNotEqualTo(upload.get(ID));
            Optional<GridFsResource> lastFile = mongoDbFileManagementAdapter.getFileById(lastFileId, TENANT_ID);
            assertThat(lastFile.isPresent());
            assertThat(lastFile.get().getGridFSFile().getMetadata().get(VERSION)).isEqualTo("1.1");

            respUpload = assetService.uploadAssetNewVersion(
                    new FileModelBuilder(file, "txt")
                            .withItemId(save.getId().toString())
                            .withIncreaseType("major")
                            .withFileName("fileMajorName")
                            .build(),
                    COLLECTION_NAME
            );
            assertThat(respUpload).isTrue();

            Optional<ItemDocument> optionalItemMajor = mongoDbAdapter.findById(save.getId(), TENANT_ID, save.getCollectionName(), ItemDocument.class);
            assertThat(optionalItemMajor.isPresent());
            LinkedHashMap<String, Object> resourcesUpdatedMajor = (LinkedHashMap<String, Object>) optionalItemMajor.get().getData().get(RESOURCES);
            assertThat(resourcesUpdatedMajor.get(PROPERTY_ORIGINAL_FILE_NAME)).isEqualTo("fileMajorName");
            ObjectId majorFileId = (ObjectId) resourcesUpdatedMajor.get(PROPERTY_RESOURCES_ID);
            assertThat(majorFileId).isNotEqualTo(upload.get(ID));
            assertThat(majorFileId).isNotEqualTo(lastFileId);
            Optional<GridFsResource> majorVersionFile = mongoDbFileManagementAdapter.getFileById(majorFileId, TENANT_ID);
            assertThat(majorVersionFile.isPresent());
            assertThat(majorVersionFile.get().getGridFSFile().getMetadata().get(VERSION)).isEqualTo("2.0");

        } catch (Exception e) {
            log.info(e.getMessage(), e);
            assertThat(false).isTrue();
        }
    }

    @Test
    void uploadAssetNewVersion_ItemId_NotExist() {
        try {
            File file = getTextFileFromResource();
            uploadFileAndGetResponse(
                    new FileModelBuilder(file, "txt")
                            .withVersionNumber("1.0")
                            .build()
            );

            Assertions.assertThatThrownBy(() -> assetService.uploadAssetNewVersion(
                    new FileModelBuilder(file, "txt")
                            .withIncreaseType("minor")
                            .withFileName("fileMinorName")
                            .withItemId(getRandomString())
                            .build(),
                    COLLECTION_NAME
            )).isInstanceOf(ResourceNotFoundBusinessException.class);

        } catch (Exception e) {
            log.info(e.getMessage(), e);
            assertThat(false).isTrue();
        }
    }

    @Test
    void uploadAssetNewVersion_FileModelNull() {
        Assertions.assertThatThrownBy(() -> assetService.uploadAssetNewVersion(null, COLLECTION_NAME))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lockVersionableAsset_ItemId_Null() {
        Assertions.assertThatThrownBy(() -> assetService.lockVersionableAsset(null, COLLECTION_NAME, TENANT_ID, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lockVersionableAsset_CollectionName_Null() {
        Assertions.assertThatThrownBy(() -> assetService.lockVersionableAsset(getRandomString(), null, TENANT_ID, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lockVersionableAsset_Database_Null() {
        Assertions.assertThatThrownBy(() -> assetService.lockVersionableAsset(getRandomString(), COLLECTION_NAME, null, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lockVersionableAsset_itemId_NotExist() {
        Boolean respUpload = assetService.lockVersionableAsset(testId(getRandomInt()).toString(), COLLECTION_NAME, TENANT_ID, currentUser);
        assertThat(respUpload).isFalse();
    }

    @Test
    void lockVersionableAsset_ok() {
        Item saved = createAndSaveTestItem(new ItemBuilder()
                .withEntityName(ENTITY_NAME)
                .withLockedState(false)
                .addUserInfoEntry(usernameClaimName, "testUser")
                .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())

        );

        assertThat((boolean) saved.getItemDTO().getData().get(PROPERTY_LOCKED)).isFalse();

        Boolean respUpload = assetService.lockVersionableAsset(saved.getId().toString(), COLLECTION_NAME, TENANT_ID, currentUser);
        assertThat(respUpload).isTrue();

        Item updated = sinergiaSDKService.getItemById(saved.getId(), COLLECTION_NAME, TENANT_ID);
        assertThat((boolean) updated.getItemDTO().getData().get(PROPERTY_LOCKED)).isTrue();
    }

    @Test
    void unlockVersionableAsset_ItemId_Null() {
        Assertions.assertThatThrownBy(() -> assetService.unlockVersionableAsset(null, COLLECTION_NAME, TENANT_ID, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unlockVersionableAsset_CollectionName_Null() {
        Assertions.assertThatThrownBy(() -> assetService.unlockVersionableAsset(getRandomString(), null, TENANT_ID, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unlockVersionableAsset_Database_Null() {
        Assertions.assertThatThrownBy(() -> assetService.unlockVersionableAsset(getRandomString(), COLLECTION_NAME, null, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unlockVersionableAsset_itemId_NotExist() {
        Boolean respUpload = assetService.unlockVersionableAsset(testId(getRandomInt()).toString(), COLLECTION_NAME, TENANT_ID, currentUser);
        assertThat(respUpload).isFalse();
    }

    @Test
    void unlockVersionableAsset_ok() {
        Item saved = createAndSaveTestItem(new ItemBuilder()
                .withEntityName(ENTITY_NAME)
                .addUserInfoEntry(usernameClaimName, "testUser")
                .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())
        );

        Boolean respUpload = assetService.lockVersionableAsset(saved.getId().toString(), COLLECTION_NAME, TENANT_ID, currentUser);
        assertThat(respUpload).isTrue();

        Item updated = sinergiaSDKService.getItemById(saved.getId(), COLLECTION_NAME, TENANT_ID);
        assertThat((boolean) updated.getItemDTO().getData().get(PROPERTY_LOCKED)).isTrue();

        respUpload = assetService.unlockVersionableAsset(saved.getId().toString(), COLLECTION_NAME, TENANT_ID, currentUser);
        assertThat(respUpload).isTrue();

        updated = sinergiaSDKService.getItemById(saved.getId(), COLLECTION_NAME, TENANT_ID);
        assertThat((boolean) updated.getItemDTO().getData().get(PROPERTY_LOCKED)).isFalse();
    }

    @Test
    void deleteItemVersion_ItemId_Null() {
        Assertions.assertThatThrownBy(() -> assetService.deleteItemVersion(null, "1.0", COLLECTION_NAME, TENANT_ID, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteItemVersion_version_Null() {
        Assertions.assertThatThrownBy(() -> assetService.deleteItemVersion(getRandomString(), null, COLLECTION_NAME, TENANT_ID, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteItemVersion_CollectionName_Null() {
        Assertions.assertThatThrownBy(() -> assetService.deleteItemVersion(getRandomString(), "1.0", null, TENANT_ID, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteItemVersion_tenant_Null() {
        Assertions.assertThatThrownBy(() -> assetService.deleteItemVersion(getRandomString(), "1.0", COLLECTION_NAME, null, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteItemVersion_user_Null() {
        Assertions.assertThatThrownBy(() -> assetService.deleteItemVersion(getRandomString(), "1.0", COLLECTION_NAME, TENANT_ID, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteItemVersion_itemId_notExsist() {
        Assertions.assertThatThrownBy(() -> assetService.deleteItemVersion(testId(getRandomInt()).toString(), "1.0", COLLECTION_NAME, TENANT_ID, currentUser))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void deleteItemVersion_versionFile_notExsist() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response = uploadFileAndGetResponse(
                    new FileModelBuilder(file, "txt")
                            .withVersionNumber("1.0")
                            .build()
            );

            LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            LinkedHashMap<String, Object> resources = buildStandardResources(fileResources, upload, file.getName());

            Item save = createAndSaveTestItem(new ItemBuilder()
                    .withEntityName(ENTITY_NAME)
                    .withResources(resources)
                    .withCurrentUser("testUser")
                    .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())

            );

            mongoDbFileManagementAdapter.replaceMetadataFieldValue((ObjectId) upload.get(ID), "itemId", save.getId().toString(), TENANT_ID);

            Assertions.assertThatThrownBy(() -> assetService.deleteItemVersion(save.getId().toString(), "2.0", COLLECTION_NAME, TENANT_ID, currentUser))
                    .isInstanceOf(ResourceNotFoundBusinessException.class);

        } catch (Exception e) {
            log.info(e.getMessage(), e);
            assertThat(false).isTrue();
        }
    }

    @Test
    void deleteItemVersion_OK() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response = uploadFileAndGetResponse(
                    new FileModelBuilder(file, "txt")
                            .withVersionNumber("1.0")
                            .build()
            );

            LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            LinkedHashMap<String, Object> resources = buildStandardResources(fileResources, upload, file.getName());

            Item save = createAndSaveTestItem(new ItemBuilder()
                    .withEntityName(ENTITY_NAME)
                    .withResources(resources)
                    .withCurrentUser("testUser")
                    .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())

            );

            mongoDbFileManagementAdapter.replaceMetadataFieldValue((ObjectId) upload.get(ID), "itemId", save.getId().toString(), TENANT_ID);

            assetService.uploadAssetNewVersion(
                    new FileModelBuilder(file, "txt")
                            .withItemId(save.getId().toString())
                            .withIncreaseType("minor")
                            .withFileName("fileMinorName")
                            .build(),
                    COLLECTION_NAME
            );

            Boolean respDelete = assetService.deleteItemVersion(save.getId().toString(), "1.0", COLLECTION_NAME, TENANT_ID, currentUser);
            assertThat(respDelete).isTrue();

            Optional<GridFsResource> lastFile = mongoDbFileManagementAdapter.getFileById((ObjectId) upload.get(ID), TENANT_ID);
            assertThat(lastFile.isEmpty());

            Optional<ItemDocument> optionalItem = mongoDbAdapter.findById(save.getId(), TENANT_ID, save.getCollectionName(), ItemDocument.class);
            assertThat(optionalItem.isPresent());
            assertThat(optionalItem.get()).isNotNull();
            LinkedHashMap<String, Object> resourcesUpdated = (LinkedHashMap<String, Object>) optionalItem.get().getData().get(RESOURCES);
            assertThat(resourcesUpdated.get(PROPERTY_ORIGINAL_FILE_NAME)).isEqualTo("fileMinorName");
            ObjectId lastFileId = (ObjectId) resourcesUpdated.get(PROPERTY_RESOURCES_ID);
            assertThat(lastFileId).isNotEqualTo(upload.get(ID));

        } catch (Exception e) {
            log.info(e.getMessage(), e);
            assertThat(false).isTrue();
        }
    }

    @Test
    void deleteItemVersion_withRestore_OK() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response = uploadFileAndGetResponse(
                    new FileModelBuilder(file, "txt")
                            .withVersionNumber("1.0")
                            .build()
            );

            LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            LinkedHashMap<String, Object> resources = buildStandardResources(fileResources, upload, file.getName());

            Item save = createAndSaveTestItem(new ItemBuilder()
                    .withEntityName(ENTITY_NAME)
                    .withResources(resources)
                    .withCurrentUser("testUser")
                    .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())

            );

            mongoDbFileManagementAdapter.replaceMetadataFieldValue((ObjectId) upload.get(ID), "itemId", save.getId().toString(), TENANT_ID);

            assetService.uploadAssetNewVersion(
                    new FileModelBuilder(file, "txt")
                            .withItemId(save.getId().toString())
                            .withIncreaseType("minor")
                            .withFileName("fileMinorName")
                            .build(),
                    COLLECTION_NAME
            );

            Optional<ItemDocument> optionalItem = mongoDbAdapter.findById(save.getId(), TENANT_ID, save.getCollectionName(), ItemDocument.class);
            assertThat(optionalItem.isPresent());
            assertThat(optionalItem.get()).isNotNull();
            LinkedHashMap<String, Object> resourcesUpdated = (LinkedHashMap<String, Object>) optionalItem.get().getData().get(RESOURCES);
            assertThat(resourcesUpdated.get(PROPERTY_ORIGINAL_FILE_NAME)).isEqualTo("fileMinorName");
            ObjectId lastFileId = (ObjectId) resourcesUpdated.get(PROPERTY_RESOURCES_ID);
            assertThat(lastFileId).isNotEqualTo(upload.get(ID));

            Boolean respDelete = assetService.deleteItemVersion(save.getId().toString(), "1.1", COLLECTION_NAME, TENANT_ID, currentUser);
            assertThat(respDelete).isTrue();

            Optional<GridFsResource> lastFile = mongoDbFileManagementAdapter.getFileById((ObjectId) upload.get(ID), TENANT_ID);
            assertThat(lastFile.isPresent());
            assertThat(lastFile.get()).isNotNull();
            Optional<GridFsResource> delFile = mongoDbFileManagementAdapter.getFileById((lastFileId), TENANT_ID);
            assertThat(delFile.isEmpty());

            Optional<ItemDocument> optionalItemRestored = mongoDbAdapter.findById(save.getId(), TENANT_ID, save.getCollectionName(), ItemDocument.class);
            assertThat(optionalItemRestored.isPresent());
            assertThat(optionalItemRestored.get()).isNotNull();
            LinkedHashMap<String, Object> resourcesUpdatedRestored = (LinkedHashMap<String, Object>) optionalItemRestored.get().getData().get(RESOURCES);
            assertThat(resourcesUpdatedRestored.get(PROPERTY_ORIGINAL_FILE_NAME)).isEqualTo(file.getName());
            ObjectId restoredFileId = (ObjectId) resourcesUpdatedRestored.get(PROPERTY_RESOURCES_ID);
            assertThat(restoredFileId).isEqualTo(upload.get(ID));

        } catch (Exception e) {
            log.info(e.getMessage(), e);
            assertThat(false).isTrue();
        }
    }

    @Test
    void deleteItemVersion_withRestore_KO_onlyOneVersion() {
        ObjectId fileId = null;
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response = uploadFileAndGetResponse(
                    new FileModelBuilder(file, "txt")
                            .withVersionNumber("1.0")
                            .build()
            );

            LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            LinkedHashMap<String, Object> resources = buildStandardResources(fileResources, upload, file.getName());

            Item save = createAndSaveTestItem(new ItemBuilder()
                    .withEntityName(ENTITY_NAME)
                    .withResources(resources)
                    .withCurrentUser("testUser")
                    .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())

            );

            fileId = (ObjectId) upload.get(ID);
            mongoDbFileManagementAdapter.replaceMetadataFieldValue(fileId, "itemId", save.getId().toString(), TENANT_ID);

            Assertions.assertThatThrownBy(() -> assetService.deleteItemVersion(save.getId().toString(), "1.0", COLLECTION_NAME, TENANT_ID, currentUser))
                    .isInstanceOf(ResourceNotFoundBusinessException.class);
        } catch (Exception e) {
            log.info(e.getMessage(), e);
            assertThat(false).isTrue();
        } finally {
            Optional<GridFsResource> lastFile = mongoDbFileManagementAdapter.getFileById(fileId, TENANT_ID);
            assertThat(lastFile.isPresent());
            assertThat(lastFile.get()).isNotNull();
        }
    }

    @Test
    void restoreVersionAsset_ItemId_Null() {
        Assertions.assertThatThrownBy(() -> assetService.restoreVersionAsset(null, "1.0", "minor", COLLECTION_NAME, TENANT_ID, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void restoreVersionAsset_version_Null() {
        Assertions.assertThatThrownBy(() -> assetService.restoreVersionAsset(getRandomString(), null, "minor", COLLECTION_NAME, TENANT_ID, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void restoreVersionAsset_CollectionName_Null() {
        Assertions.assertThatThrownBy(() -> assetService.restoreVersionAsset(getRandomString(), "1.0", "minor", null, TENANT_ID, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void restoreVersionAsset_tenant_Null() {
        Assertions.assertThatThrownBy(() -> assetService.restoreVersionAsset(getRandomString(), "1.0", "minor", COLLECTION_NAME, null, currentUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void restoreVersionAsset_user_Null() {
        Assertions.assertThatThrownBy(() -> assetService.restoreVersionAsset(getRandomString(), "1.0", "minor", COLLECTION_NAME, TENANT_ID, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void restoreVersionAsset_itemId_notExsist() {
        Assertions.assertThatThrownBy(() -> assetService.restoreVersionAsset(testId(getRandomInt()).toString(), "1.0", "minor", COLLECTION_NAME, TENANT_ID, currentUser))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void restoreVersionAsset_fileWithItem_notExsist() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response = uploadFileAndGetResponse(
                    new FileModelBuilder(file, "txt")
                            .withVersionNumber("1.0")
                            .build()
            );

            LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            LinkedHashMap<String, Object> resources = buildStandardResources(fileResources, upload, file.getName());

            Item save = createAndSaveTestItem(new ItemBuilder()
                    .withEntityName(ENTITY_NAME)
                    .withResources(resources)
                    .withCurrentUser("testUser")
                    .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())

            );

            Assertions.assertThatThrownBy(() -> assetService.restoreVersionAsset(save.getId().toString(), "1.0", "minor", COLLECTION_NAME, TENANT_ID, currentUser))
                    .isInstanceOf(ResourceNotFoundBusinessException.class);
        } catch (Exception e) {
            log.info(e.getMessage(), e);
            assertThat(false).isTrue();
        }
    }

    @Test
    void restoreVersionAsset_itemVersionFile_notExsist() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response = uploadFileAndGetResponse(
                    new FileModelBuilder(file, "txt")
                            .withVersionNumber("1.0")
                            .build()
            );

            LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            LinkedHashMap<String, Object> resources = buildStandardResources(fileResources, upload, file.getName());

            Item save = createAndSaveTestItem(new ItemBuilder()
                    .withEntityName(ENTITY_NAME)
                    .withResources(resources)
                    .withCurrentUser("testUser")
                    .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())

            );

            mongoDbFileManagementAdapter.replaceMetadataFieldValue((ObjectId) upload.get(ID), "itemId", save.getId().toString(), TENANT_ID);

            Assertions.assertThatThrownBy(() -> assetService.restoreVersionAsset(save.getId().toString(), "1.1", "minor", COLLECTION_NAME, TENANT_ID, currentUser))
                    .isInstanceOf(ResourceNotFoundBusinessException.class);
        } catch (Exception e) {
            log.info(e.getMessage(), e);
            assertThat(false).isTrue();
        }
    }

    @Test
    void restoreVersionAsset_OK() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response = uploadFileAndGetResponse(
                    new FileModelBuilder(file, "txt")
                            .withVersionNumber("1.0")
                            .build()
            );

            LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            LinkedHashMap<String, Object> resources = buildStandardResources(fileResources, upload, file.getName());

            Item save = createAndSaveTestItem(new ItemBuilder()
                    .withEntityName(ENTITY_NAME)
                    .withResources(resources)
                    .withCurrentUser("testUser")
                    .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())

            );

            mongoDbFileManagementAdapter.replaceMetadataFieldValue((ObjectId) upload.get(ID), "itemId", save.getId().toString(), TENANT_ID);

            assetService.uploadAssetNewVersion(
                    new FileModelBuilder(file, "txt")
                            .withItemId(save.getId().toString())
                            .withIncreaseType("minor")
                            .withFileName("fileMinorName")
                            .build(),
                    COLLECTION_NAME
            );

            Optional<ItemDocument> optionalItem = mongoDbAdapter.findById(save.getId(), TENANT_ID, save.getCollectionName(), ItemDocument.class);
            assertThat(optionalItem.isPresent());
            assertThat(optionalItem.get()).isNotNull();
            LinkedHashMap<String, Object> resourcesUpdated = (LinkedHashMap<String, Object>) optionalItem.get().getData().get(RESOURCES);
            assertThat(resourcesUpdated.get(PROPERTY_ORIGINAL_FILE_NAME)).isEqualTo("fileMinorName");
            ObjectId lastFileId = (ObjectId) resourcesUpdated.get(PROPERTY_RESOURCES_ID);
            assertThat(lastFileId).isNotEqualTo(upload.get(ID));

            Boolean respRestore = assetService.restoreVersionAsset(save.getId().toString(), "1.0", "minor", COLLECTION_NAME, TENANT_ID, currentUser);
            assertThat(respRestore).isTrue();

            Optional<ItemDocument> optionalItemRestored = mongoDbAdapter.findById(save.getId(), TENANT_ID, save.getCollectionName(), ItemDocument.class);
            assertThat(optionalItemRestored.isPresent());
            assertThat(optionalItemRestored.get()).isNotNull();
            LinkedHashMap<String, Object> resourcesUpdatedRestored = (LinkedHashMap<String, Object>) optionalItemRestored.get().getData().get(RESOURCES);
            assertThat(resourcesUpdatedRestored.get(PROPERTY_ORIGINAL_FILE_NAME)).isEqualTo(file.getName());
            ObjectId restoredFileId = (ObjectId) resourcesUpdatedRestored.get(PROPERTY_RESOURCES_ID);
            assertThat(restoredFileId).isEqualTo(upload.get(ID));

        } catch (Exception e) {
            log.info(e.getMessage(), e);
            assertThat(false).isTrue();
        }
    }

    @Test
    void getItemVersions_ItemId_Null() {
        Assertions.assertThatThrownBy(() -> assetService.getItemVersions(null, COLLECTION_NAME, TENANT_ID))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getItemVersions_CollectionName_Null() {
        Assertions.assertThatThrownBy(() -> assetService.getItemVersions(getRandomString(), null, TENANT_ID))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getItemVersions_tenant_Null() {
        Assertions.assertThatThrownBy(() -> assetService.getItemVersions(getRandomString(), COLLECTION_NAME, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getItemVersions_fileWithItem_notExsist() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response = uploadFileAndGetResponse(
                    new FileModelBuilder(file, "txt")
                            .withVersionNumber("1.0")
                            .build()
            );

            LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            LinkedHashMap<String, Object> resources = buildStandardResources(fileResources, upload, file.getName());

            Item save = createAndSaveTestItem(new ItemBuilder()
                    .withEntityName(ENTITY_NAME)
                    .withResources(resources)
                    .withCurrentUser("testUser")
                    .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())

            );

            Assertions.assertThatThrownBy(() -> assetService.getItemVersions(save.getId().toString(), COLLECTION_NAME, TENANT_ID))
                    .isInstanceOf(ResourceNotFoundBusinessException.class);
        } catch (Exception e) {
            log.info(e.getMessage(), e);
            assertThat(false).isTrue();
        }
    }

    @Test
    void getItemVersions_OK() {
        try {
            File file1 = getTextFileFromResource();
            File file2 = getPdfFileFromResource();

            LinkedHashMap<String, Object> response = uploadFileAndGetResponse(
                    new FileModelBuilder(file1, "txt")
                            .withVersionNumber("1.0")
                            .withCreationProfile(zoonProfile.getId().toHexString())
                            .build()
            );

            LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            LinkedHashMap<String, Object> resources = buildStandardResources(fileResources, upload, file1.getName());

            Item save = createAndSaveTestItem(new ItemBuilder()
                    .withEntityName(ENTITY_NAME)
                    .withResources(resources)
                    .withCurrentUser("testUser")
                    .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())

            );

            mongoDbFileManagementAdapter.replaceMetadataFieldValue((ObjectId) upload.get(ID), "itemId", save.getId().toString(), TENANT_ID);

            assetService.uploadAssetNewVersion(
                    new FileModelBuilder(file2, "txt")
                            .withItemId(save.getId().toString())
                            .withIncreaseType("minor")
                            .withCreationProfile(zoonProfile.getId().toHexString())
                            .build(),
                    COLLECTION_NAME
            );

            List<VersionDTO> versions = assetService.getItemVersions(save.getId().toString(), COLLECTION_NAME, TENANT_ID);
            assertThat(versions.size()).isEqualTo(2);

            Optional<VersionDTO> version1 = versions.stream()
                    .filter(v -> file1.getName().equals(v.getOriginalFileName()))
                    .findFirst();

            Optional<VersionDTO> version2 = versions.stream()
                    .filter(v -> file2.getName().equals(v.getOriginalFileName()))
                    .findFirst();

            assertThat(version1).isPresent();
            assertThat(version2).isPresent();
            assertThat(version1.get().getVersion()).isEqualTo("1.0");
            assertThat(version1.get().getPreview()).isNull();
            assertThat(version2.get().getVersion()).isEqualTo("1.1");
            assertThat(version2.get().getPreview()).isNotNull();
            assertThat(version2.get().getPreview()).isNotEmpty();

        } catch (Exception e) {
            log.info(e.getMessage(), e);
            assertThat(false).isTrue();
        }
    }

    @Test
    void getAssets_ItemId_Null() {
        Assertions.assertThatThrownBy(() -> assetService.getAssets(null, COLLECTION_NAME, TENANT_ID))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getAssets_CollectionName_Null() {
        Assertions.assertThatThrownBy(() -> assetService.getAssets(getRandomString(), null, TENANT_ID))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getAssets_tenant_Null() {
        Assertions.assertThatThrownBy(() -> assetService.getAssets(getRandomString(), COLLECTION_NAME, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getAssets_itemId_notExsist() {
        Assertions.assertThatThrownBy(() -> assetService.getAssets(testId(getRandomInt()).toString(), COLLECTION_NAME, TENANT_ID))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void getAssets_sinergiaEntityModelId_notExsist() {
        Item item = new ItemBuilder()
                .withEntityName("FAKE_ENTITY_NAME")
                .withCurrentUser("testUser")
                .build();

        item.getItemDTO().getData().put("sinergiaEntityModelId", testId(getRandomInt()));
        LinkedHashMap<String, Object> sinergiaFileAsset = new LinkedHashMap<>();
        LinkedHashMap<String, Object> assetProperty = new LinkedHashMap<>();
        assetProperty.put(ASSET_LIST, new ArrayList<>());
        sinergiaFileAsset.put(ASSET, assetProperty);
        item.getItemDTO().getData().put(PROPERTY_ZOON_FILE_ASSET, sinergiaFileAsset);

        Assertions.assertThatThrownBy(() -> sinergiaSDKService.createItem(item, Map.of()))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void getAssets_sinergiaEntityModelId_ok() {
        try {
            LinkedHashMap<String, Object> asset = new LinkedHashMap<>();
            asset.put("entityId", "13427f86-145a-41f9-b14a-108984eddbed");
            asset.put(PROPERTY_ITEM_ID, "13427f86-145a-41f9-b14a-108984eddbed");
            asset.put(PROPERTY_ENTITY_NAME, ASSET_ENTITY_NAME);
            asset.put("entityLabelMultilingual", new LabelTranslationDTO("et.entityType"));
            asset.put(VERSION, "1.1");
            asset.put("name1", "prop1");
            asset.put("name2", "prop2");

            LinkedHashMap<String, Object> resources = new LinkedHashMap<>();
            resources.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, 2929L);
            resources.put(PROPERTY_ORIGINAL_FILE_NAME, "filename.txt");
            resources.put(PROPERTY_FILE_EXTENSION, "txt");
            resources.put(MIME_TYPE, "text");
            asset.put(RESOURCES, resources);

            List<LinkedHashMap<String, Object>> assetList = new ArrayList<>();
            assetList.add(asset);

            LinkedHashMap<String, Object> sinergiaFileAsset = new LinkedHashMap<>();
            LinkedHashMap<String, Object> assetProperty = new LinkedHashMap<>();
            assetProperty.put(ASSET_LIST, assetList);
            assetProperty.put("entityJcrName", ASSET_ENTITY_NAME);
            sinergiaFileAsset.put(ASSET_ENTITY_NAME, assetProperty);

            Item save = createAndSaveTestItem(new ItemBuilder()
                    .withEntityName(ENTITY_NAME)
                    .withData("sinergiaEntityModelId", sinergiaEntityModelId)
                    .withData(PROPERTY_ZOON_FILE_ASSET, sinergiaFileAsset)
                    .addUserInfoEntry(CURRENT_USER, "testUser")
                    .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())

            );

            save.getItemDTO().setSinergiaEntityModelId(sinergiaEntityModelId);

            LinkedHashMap<String, Object> assetSaved = assetService.getAssets(save.getId().toString(), COLLECTION_NAME, TENANT_ID);
            assertThat(assetSaved).isNotNull();
            List<LinkedHashMap<String, Object>> itemAssetList = (List<LinkedHashMap<String, Object>>) assetSaved.get(ASSET_LIST);
            assertThat(itemAssetList).isNotNull();
            assertThat(itemAssetList).isNotEmpty();
            LinkedHashMap<String, Object> itemAsset = itemAssetList.get(0);
            assertThat(itemAsset.get(PROPERTY_ITEM_ID)).isEqualTo("13427f86-145a-41f9-b14a-108984eddbed");
            assertThat(itemAsset.get(PROPERTY_ENTITY_NAME)).isEqualTo(ASSET_ENTITY_NAME);
            assertThat(itemAsset.get(PROPERTY_ENTITY_LABEL_MULTILINGUAL)).isNotNull();
            assertThat(itemAsset.get(PROPERTY_ZOON_ASSET_VERSION)).isEqualTo("1.1");
            assertThat(itemAsset.get("name1")).isEqualTo("prop1");
            assertThat(itemAsset.get("name2")).isEqualTo("prop2");
            LinkedHashMap<String, Object> resourcesAsset = (LinkedHashMap<String, Object>) itemAsset.get(RESOURCES);
            assertThat(resourcesAsset).isNotNull();
            assertThat(resourcesAsset.get(PROPERTY_FILE_SIZE_USER_FRIENDLY)).isEqualTo(2929L);
            assertThat(resourcesAsset.get(PROPERTY_ORIGINAL_FILE_NAME)).isEqualTo("filename.txt");
            assertThat(resourcesAsset.get(PROPERTY_FILE_EXTENSION)).isEqualTo("txt");
            assertThat(resourcesAsset.get(MIME_TYPE)).isEqualTo("text");

        } catch (Exception e) {
            log.error(e.getMessage(), e);
            assertThat(false).isTrue();
        }
    }

    @Test
    void getAssets_excludesEmbeddedContentsThatAreNotAssets() {
        try {
            // Contenuto asset: entità con flag documento/asset.
            LinkedHashMap<String, Object> assetRow = new LinkedHashMap<>();
            assetRow.put(PROPERTY_ITEM_ID, "6ab7e969561a562ab7593701");
            assetRow.put(PROPERTY_ENTITY_NAME, ASSET_ENTITY_NAME);
            LinkedHashMap<String, Object> assetBucket = new LinkedHashMap<>();
            assetBucket.put(ASSET_LIST, new ArrayList<>(List.of(assetRow)));
            assetBucket.put("entityJcrName", ASSET_ENTITY_NAME);

            // Bucket legacy "asset" misto: la chiave della mappa non dice nulla sull'entità
            // realmente memorizzata, che è dichiarata sulla riga. La nota va esclusa, l'asset
            // va incluso e va esposto e autorizzato con la propria entità, non con la chiave.
            LinkedHashMap<String, Object> noteRow = new LinkedHashMap<>();
            noteRow.put(PROPERTY_ITEM_ID, "6ab7e969561a562ab7593702");
            noteRow.put(PROPERTY_ENTITY_NAME, NOTE_ENTITY_NAME);
            LinkedHashMap<String, Object> legacyAssetRow = new LinkedHashMap<>();
            legacyAssetRow.put(PROPERTY_ITEM_ID, "6ab7e969561a562ab7593703");
            legacyAssetRow.put(PROPERTY_ENTITY_NAME, ASSET_ENTITY_NAME);
            LinkedHashMap<String, Object> noteBucket = new LinkedHashMap<>();
            noteBucket.put(ASSET_LIST, new ArrayList<>(List.of(noteRow, legacyAssetRow)));

            LinkedHashMap<String, Object> sinergiaFileAsset = new LinkedHashMap<>();
            sinergiaFileAsset.put(ASSET_ENTITY_NAME, assetBucket);
            sinergiaFileAsset.put(ASSET, noteBucket);

            Item save = createAndSaveTestItem(new ItemBuilder()
                    .withEntityName(ENTITY_NAME)
                    .withData("sinergiaEntityModelId", sinergiaEntityModelId)
                    .withData(PROPERTY_ZOON_FILE_ASSET, sinergiaFileAsset)
                    .addUserInfoEntry(CURRENT_USER, "testUser")
                    .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())
            );

            LinkedHashMap<String, Object> assets = assetService.getAssets(
                    save.getId().toString(), COLLECTION_NAME, TENANT_ID);

            List<LinkedHashMap<String, Object>> itemAssetList =
                    (List<LinkedHashMap<String, Object>>) assets.get(ASSET_LIST);
            assertThat(itemAssetList).hasSize(2);
            assertThat(itemAssetList).allSatisfy(row -> {
                assertThat(row.get(PROPERTY_ENTITY_NAME)).isEqualTo(ASSET_ENTITY_NAME);
                assertThat(row.get("entityJcrName")).isEqualTo(ASSET_ENTITY_NAME);
            });

            Map<String, Object> permissions = (Map<String, Object>) assets.get("permissions");
            assertThat(permissions).containsKey(ASSET_ENTITY_NAME);
            assertThat(permissions).doesNotContainKey(ASSET);
            assertThat(permissions).doesNotContainKey(NOTE_ENTITY_NAME);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            assertThat(false).isTrue();
        }
    }

    // ============= WORKFLOW INITIALIZATION =============

    void initWorkflow() {
        System.setProperty("mvel2.disable.jit", "true");

        String restUrl = "http://" + kieServer.getHost() + ":" +
                kieServer.getMappedPort(8080) +
                "/kie-server/services/rest/server";

        JbpmServerConfigDocument ksc = new JbpmServerConfigDocument();
        ksc.setTenantId(TENANT_ID);
        ksc.setPassword("admin");
        ksc.setUsername("admin");
        ksc.setUrl(restUrl);
        jbpmServerConfigDocumentAdapter.save(ksc, MASTER_DB_NAME, KIE_SERVER_CONFIG_COLLECTION);

        KieServicesConfiguration conf =
                KieServicesFactory.newRestConfiguration(restUrl, "admin", "admin");
        conf.setMarshallingFormat(MarshallingFormat.JSON);
        conf.setTimeout(120_000);

        kieClient = KieServicesFactory.newKieServicesClient(conf);

        Awaitility.await()
                .pollInterval(Duration.ofSeconds(3))
                .atMost(Duration.ofMinutes(2))
                .until(() -> kieClient.getServerInfo()
                        .getType() == ServiceResponse.ResponseType.SUCCESS);

        ReleaseId rel = KieServices.Factory.get()
                .newReleaseId("it.hndigee", "holiday-request", "1.0-test");

        KieContainerResource kcr =
                new KieContainerResource("holiday_1.0",
                        new org.kie.server.api.model.ReleaseId(
                                rel.getGroupId(), rel.getArtifactId(), rel.getVersion()));

        ServiceResponse<?> resp = kieClient.createContainer("holiday_1.0", kcr);

        if (resp.getType() == ServiceResponse.ResponseType.FAILURE && resp.getMsg().contains("already exists")) {
            resp = kieClient.updateReleaseId("holiday_1.0", kcr.getReleaseId());
        }

        if (resp.getType() != ServiceResponse.ResponseType.SUCCESS) {
            throw new IllegalStateException("Deploy KJAR fallito: " + resp.getMsg());
        }
    }
}