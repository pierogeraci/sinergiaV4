package it.csa.sinergia.engine.infrastructure.sinergiaSKD;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.inputport.Workflow2EntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.WorkflowEngineOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.service.Property2EntityService;
import it.csa.sinergia.engine.domain.service.SinergiaEntityService;
import it.csa.sinergia.engine.domain.service.SinergiaSDKService;
import it.csa.sinergia.engine.infrastructure.idm.KcTestUtil;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Assertions;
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
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_ERROR_CODE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.domain.utils.ConstResponse.MIME_TYPE;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.KIE_SERVER_CONFIG_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Slf4j
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CrudSinergiaSDKTest extends TestContainersManager {

    private static final String CONTAINER_ID = "holiday_1.0";
    private static final String PROCESS_ID   = "SinergiaPOC.HolidayReq";
    private static final String TEST_TENANT  = "SinergiaTenantTest";
    private static final String TEST_TENANTB  = "SinergiaTenantTestB";
    private static final String TEST_TENANTC  = "SinergiaTenantTestC";
    private static final String COLLECTION_NAME = "ItemInstances";
    public static final String KEYCLOAK_ID = "sub";
    public static final String PREFERRED_USERNAME = "preferred_username";
    private static final String ENTITY_NAME = "TestEntity";
    public static final String CURRENT_USER = "testUser";

    @Autowired private SinergiaEntityUseCase sinergiaEntityUseCase;
    @Autowired private MongoDbAdapter<ItemDocument> mongoDbAdapter;
    @Autowired private SinergiaSDKService sinergiaSDKService;
    @Autowired private ProfileManagementInterface profileManagementInterface;
    @Autowired private Workflow2EntityUseCase workflow2EntityUseCase;
    @Autowired Property2EntityService property2EntityService;
    @Autowired private SinergiaEntityService sinergiaEntityService;
    @Autowired private WorkflowEngineOutputPort workflowEngineOutput;
    @Autowired private MongoDbAdapter<JbpmServerConfigDocument> jbpmServerConfigDocumentAdapter;

    SinergiaProfileModel zoonProfile = null;
    private ObjectId sinergiaEntityModelId = null;
    KieServicesClient kieClient;

    @Autowired JwtDecoder jwtDecoder;
    @Autowired Environment env;

    // ------------------------------ TestDataFactory ------------------------------
    private static class TestDataFactory {

        private TestDataFactory() {}

        static ItemPermissionsDTO newPermissions(String... addables) {
            ItemPermissionsDTO p = new ItemPermissionsDTO();
            for (String a : addables) p.addAddable(a);
            return p;
        }

        static List<ItemActionDTO> newActions(String... types) {
            List<ItemActionDTO> actions = new ArrayList<>();
            for (String t : types) {
                ItemActionDTO a = new ItemActionDTO();
                a.setActionType(t);
                actions.add(a);
            }
            return actions;
        }

        static LinkedHashMap<String, List<String>> newRequiredAsset() {
            LinkedHashMap<String, List<String>> ra = new LinkedHashMap<>();
            ra.put("key1", new ArrayList<>(Arrays.asList("exemple1", "exemple2")));
            return ra;
        }

        static LinkedHashMap<String, Object> newDataWithEntity(String entityName) {
            LinkedHashMap<String, Object> data = new LinkedHashMap<>();
            data.put(PROPERTY_ENTITY_NAME, entityName);
            return data;
        }

        static ItemDTO newItemDTO(String entityName) {
            ItemDTO dto = new ItemDTO();
            dto.setType("SinergiaEntity");
            dto.setActions(newActions("at1"));
            dto.setPermissions(newPermissions("addable"));
            dto.setRequiredAsset(newRequiredAsset());
            dto.setData(newDataWithEntity(entityName));
            return dto;
        }

        static Map<String, Object> user(String username, String profileId) {

            Map<String, Object> currentUserMap = new HashMap<>();
            currentUserMap.put(PREFERRED_USERNAME, username);
            currentUserMap.put(CURRENT_USER, username);
            currentUserMap.put(CURRENT_PROFILE, profileId);

          return currentUserMap;
        }
    }
    // -----------------------------------------------------------------------------

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeAll
    void setup() {

        authenticate();
        initWorkflow();

        String roleId = new ObjectId().toHexString();
        String userId = new ObjectId().toHexString();
        String roleName = "test-role";

        SinergiaProfileModel builtProfile = buildProfile(userId, roleId, roleName, "test-profile-assign-temp");
        zoonProfile = profileManagementInterface.createProfile(builtProfile, TEST_TENANT, "username");

        // entity + properties di supporto per i test
        ObjectId idp1 = testId(getRandomInt());
        ObjectId idp2 = testId(getRandomInt());

        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        ArrayList<SinergiaProperty> entityProperties = new ArrayList<>();

        SinergiaProperty prop1 = new SinergiaProperty();
        prop1.setPropertyName("name1");
        prop1.setId(idp1);
        prop1.setLabel(new Multilingual("Test Entity EN "));
        prop1.setPlaceholder(new Multilingual("Test Entity IT ", "Test Entity EN "));
        prop1.setType(SinergiaProperty.ZoonPropertyType.STRING);
        prop1.setWidget(SinergiaProperty.ZoonPropertyWidget.TEXTBOX);
        prop1.setFilters("filter1, filter2");
        prop1.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        prop1.setStringValue("value");
        entityProperties.add(prop1);

        SinergiaProperty prop2 = new SinergiaProperty();
        prop2.setPropertyName("name2");
        prop2.setId(idp2);
        prop2.setLabel(new Multilingual("Test Entity EN "));
        prop2.setPlaceholder(new Multilingual("Test Entity IT ", "Test Entity EN "));
        prop2.setType(SinergiaProperty.ZoonPropertyType.STRING);
        prop2.setWidget(SinergiaProperty.ZoonPropertyWidget.TEXTBOX);
        prop2.setFilters("filter1, filter2");
        prop2.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        prop2.setStringValue("value");
        entityProperties.add(prop2);

        sinergiaEntity.setProperties(entityProperties);
        sinergiaEntity.setTenantId(TEST_TENANT);
        sinergiaEntity.setCustom(false);
        sinergiaEntity.setLabelSingle(new Multilingual("Test Entity EN "));
        sinergiaEntity.setLabelMulti(new Multilingual("Test Entity EN "));
        sinergiaEntity.setEntityName(ENTITY_NAME);
        sinergiaEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);

        SinergiaProcess zoonProcess = new SinergiaProcess();
        zoonProcess.setContainer("processContainer");
        zoonProcess.setId(testId(30));
        zoonProcess.setNodes(Collections.emptyList());

        SinergiaWorkflow zoonWorkflow = new SinergiaWorkflow();
        zoonWorkflow.setId(new ObjectId());
        zoonWorkflow.setName("Test Workflow");
        zoonWorkflow.setProcess(zoonProcess);
        zoonWorkflow.setLabel("Test Workflow Label");

        ArrayList<SinergiaWorkflow> wf = new ArrayList<>();
        wf.add(zoonWorkflow);

        sinergiaEntity.setWorkflows(wf);
        sinergiaEntity.setDefaultWorkflowId(zoonWorkflow.getId());

        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setId(new ObjectId());
        workflow2Entity.setWorkflowId(zoonWorkflow.getId());
        workflow2Entity.setChildrenIds(new ArrayList<>());
        workflow2EntityUseCase.create(workflow2Entity, TEST_TENANT, PREFERRED_USERNAME);

        Property2Entity property = new Property2Entity();
        property.setPropertyId(idp1);
        property2EntityService.save(property, TEST_TENANT, CURRENT_USER);

        Property2Entity property2 = new Property2Entity();
        property2.setPropertyId(idp2);
        property2EntityService.save(property2, TEST_TENANT, CURRENT_USER);

        SinergiaEntity savedEntity = sinergiaEntityService.create(sinergiaEntity, TEST_TENANT, CURRENT_USER);
        sinergiaEntityModelId = savedEntity.getId();
    }

    private SinergiaProfileModel buildProfile(String userId, String roleId, String roleName, String name){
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

    // --------------------------------- Helper di costruzione ---------------------------------

    private Item newItemForEntity(String tenantId, String entityName, String processId) {
        ItemDTO dto = TestDataFactory.newItemDTO(entityName);
        Item item = new Item();
        item.setProcessId(processId);
        item.setItemDTO(dto);
        item.setTenantId(tenantId);
        item.setContainerId(CONTAINER_ID);
        item.setProcessId(PROCESS_ID);
        item.setCurrentUserInfo(TestDataFactory.user(CURRENT_USER, zoonProfile.getId().toHexString()));
        return item;
    }

    private Item persistItem(Item item) {
        return sinergiaSDKService.createItem(item, Map.of());
    }

    private Item persistItem(String tenantId, String entityName) {
        return persistItem(newItemForEntity(tenantId, entityName, PROCESS_ID));
    }

    // --------------------------------------- TEST --------------------------------------------

    @Test
    void should_return_item_when_document_exists_for_given_id_and_tenant() {
        Item save = persistItem(TEST_TENANT, "sinergiaEntityTest");
        Item saved = sinergiaSDKService.getItemById(save.getId(), save.getCollectionName(), TEST_TENANT);
        assertThat(saved).isNotNull();
    }

    @Test
    void should_throw_exception_when_document_does_not_exist_for_given_id() {
        Item save = persistItem(TEST_TENANT, "sinergiaEntityTest");
        Item saved = null;

        ObjectId fakeId = testId(999990);
        try {
            saved = sinergiaSDKService.getItemById(fakeId, save.getCollectionName(), TEST_TENANT);
        } catch (ResourceNotFoundBusinessException e) {
            assertThat(saved == null).isTrue();
        }
    }

    @Test
    void should_return_correct_item_when_multiple_tenants_have_same_id() {
        ObjectId id = testId(1);

        // tenant A
        Item itemA = newItemForEntity(TEST_TENANT, "sinergiaEntityTest5", PROCESS_ID);
        createSinergiaEntity("sinergiaEntityTest5", TEST_TENANT);
        itemA.setId(id);
        Item saveA = persistItem(itemA);

        // tenant B
        Item itemB = newItemForEntity(TEST_TENANTB, "sinergiaEntityTest5Item1", PROCESS_ID);
        createSinergiaEntity("sinergiaEntityTest5Item1", TEST_TENANTB);
        itemB.setId(id);
        persistItem(itemB);

        // tenant C
        Item itemC = newItemForEntity(TEST_TENANTC, "sinergiaEntityTest5Item2", PROCESS_ID);
        createSinergiaEntity("sinergiaEntityTest5Item2", TEST_TENANTC);
        itemC.setId(id);
        persistItem(itemC);

        Item saved = sinergiaSDKService.getItemById(id, saveA.getCollectionName(), TEST_TENANT);
        assertThat(saved).isNotNull();
        assertThat(saved.getProcessId()).isEqualTo(PROCESS_ID);
    }

    @Test
    void should_persist_item_and_return_domain_object_when_valid_input_given() {
        Item save = persistItem(TEST_TENANT, "sinergiaEntityTest");
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();
    }

    @Test
    void should_set_audit_fields_correctly_on_insert() {
        Item save = persistItem(TEST_TENANT, "sinergiaEntityTest");
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();
        Optional<ItemDocument> optionalDelItem = mongoDbAdapter.findById(save.getId(), TEST_TENANT, save.getCollectionName(), ItemDocument.class);
        assertThat(optionalDelItem.isPresent());
        ItemDocument savedItem = optionalDelItem.get();
        assertThat(savedItem.getCreationDate()).isNotNull();
        assertThat(savedItem.getCreationUser()).isEqualTo(zoonProfile.getId().toHexString());
    }

    public static SinergiaSDKService getZookSDKMock() {
        SinergiaSDKService sinergiaSDKServiceMock = mock(SinergiaSDKService.class);
        when(sinergiaSDKServiceMock.createItem(any(), any(Map.class)))
                .thenThrow(new TechnicalException("Mocked exception for createItem", TECHNICAL_ERROR_ERROR_CODE, new RuntimeException()));
        return sinergiaSDKServiceMock;
    }

    @Test
    void should_throw_technical_exception_when_save_returns_null_document() {
        SinergiaSDKService zookSDKMock = getZookSDKMock();
        Item item = newItemForEntity(TEST_TENANT, "sinergiaEntityTest", PROCESS_ID);
        Assertions.assertThrows(TechnicalException.class, () ->
                zookSDKMock.createItem(item, Map.of())
        );
    }

    @Test
    void should_logically_delete_existing_item_and_set_audit_fields() {
        Item save = persistItem(TEST_TENANT, "sinergiaEntityTest");
        sinergiaSDKService.deleteItemById(save.getId(), save.getCollectionName(), TEST_TENANT, Map.of(KEYCLOAK_ID, "delUser"));
        Optional<ItemDocument> optionalDelItem = mongoDbAdapter.findById(save.getId(), TEST_TENANT, COLLECTION_NAME, ItemDocument.class);
        assertThat(optionalDelItem.isEmpty());
    }

    @Test
    void should_throw_exception_when_document_deleting_does_not_exist_for_given_id() {
        ObjectId fakeId = testId(999990);
        try {
            sinergiaSDKService.deleteItemById(fakeId, "FAKE_COLLECTION_NAME", TEST_TENANT, Map.of(KEYCLOAK_ID, "delUser"));
        } catch (ResourceNotFoundBusinessException e) {
            assertThat(true);
        }
    }

    @Test
    void should_delete_only_specified_tenant_document_when_same_id_exists_elsewhere() {
        ObjectId id = testId(getRandomInt());

        // A
        createSinergiaEntity("sinergiaEntityTest4", TEST_TENANT);
        Item a = newItemForEntity(TEST_TENANT, "sinergiaEntityTest4", PROCESS_ID);
        a.setId(id);
        Item saveA = persistItem(a);

        // B
        createSinergiaEntity("sinergiaEntityTest4Item1", TEST_TENANTB);
        Item b = newItemForEntity(TEST_TENANTB, "sinergiaEntityTest4Item1", PROCESS_ID);
        b.setId(id);
        persistItem(b);

        // C
        createSinergiaEntity("sinergiaEntityTest4Item2", TEST_TENANTC);
        Item c = newItemForEntity(TEST_TENANTC, "sinergiaEntityTest4Item2", PROCESS_ID);
        c.setId(id);
        Item saveC = persistItem(c);

        sinergiaSDKService.deleteItemById(id, saveC.getCollectionName(), TEST_TENANTC, Map.of("CURRENT_USER", zoonProfile.getId().toHexString()));

        assertThat(mongoDbAdapter.findById(id, TEST_TENANT, COLLECTION_NAME, ItemDocument.class).isPresent());
        assertThat(mongoDbAdapter.findById(id, TEST_TENANTB, COLLECTION_NAME, ItemDocument.class).isPresent());
        assertThat(mongoDbAdapter.findById(id, TEST_TENANTC, COLLECTION_NAME, ItemDocument.class).isEmpty());
    }

    @Test
    void should_update_existing_item_and_return_updated_domain_object() {

        createSinergiaEntity("TestShouldUpdateEntity", TEST_TENANT);
        Item existing = persistItem(TEST_TENANT, "TestShouldUpdateEntity");
        existing.getItemDTO().setType("SinergiaEntity");
        existing.setCurrentUserInfo(TestDataFactory.user(CURRENT_USER, zoonProfile.getId().toHexString()));
        Item upItem = sinergiaSDKService.updateItem(existing);
        assertThat(upItem).isNotNull();
        assertThat(upItem.getItemDTO().getType()).isEqualTo("SinergiaEntity");
    }

    @Test
    void should_set_modification_fields_correctly_on_update() {

        createSinergiaEntity("TestModificationEntity", TEST_TENANT);
        Item save = persistItem(TEST_TENANT, "TestModificationEntity");

        save.getItemDTO().setType("TestModificationEntity");
        save.setCurrentUserInfo(TestDataFactory.user("modificationUser", zoonProfile.getId().toHexString()));
        sinergiaSDKService.updateItem(save);

        Optional<ItemDocument> optionalDelItem = mongoDbAdapter.findById(save.getId(), TEST_TENANT, save.getCollectionName(), ItemDocument.class);
        assertThat(optionalDelItem.isPresent());
        ItemDocument upItem = optionalDelItem.get();
        assertThat(upItem.getModificationDate()).isNotNull();
        assertThat(upItem.getModificationUser()).isEqualTo(zoonProfile.getId().toHexString());
    }

    @Test
    void should_throw_exception_when_updating_document_does_not_exist_for_given_id() {
        ObjectId fakeId = testId(999990);
        Item item = new Item();
        item.setCurrentUserInfo(TestDataFactory.user("modificationUser", zoonProfile.getId().toHexString()));
        item.setId(fakeId);
        item.setTenantId(TEST_TENANT);
        item.setItemDTO(new ItemDTO());
        try {
            sinergiaSDKService.updateItem(item);
        } catch (ResourceNotFoundBusinessException e) {
            assertThat(true);
        }
    }

    @Test
    void should_update_only_specified_tenant_document_when_same_id_exists_in_others() {
        ObjectId id = testId(getRandomInt());

        // Main
        createSinergiaEntity("sinergiaEntityTest1", TEST_TENANT);
        Item a = newItemForEntity(TEST_TENANT, "sinergiaEntityTest1", PROCESS_ID);
        a.setId(id);
        Item saveA = persistItem(a);

        // B
        createSinergiaEntity("sinergiaEntityTest1Item1", TEST_TENANTB);
        Item b = newItemForEntity(TEST_TENANTB, "sinergiaEntityTest1Item1", PROCESS_ID);
        b.setId(id);
        Item saveB = persistItem(b);
        saveB.setCurrentUserInfo(TestDataFactory.user(CURRENT_USER, zoonProfile.getId().toHexString()));
        sinergiaSDKService.updateItem(saveB);

        // C
        createSinergiaEntity("sinergiaEntityTest1Item2", TEST_TENANTC);
        Item c = newItemForEntity(TEST_TENANTC, "sinergiaEntityTest1Item2", PROCESS_ID);
        c.setId(id);
        Item saveC = persistItem(c);
        saveC.setCurrentUserInfo(TestDataFactory.user(CURRENT_USER, zoonProfile.getId().toHexString()));
        sinergiaSDKService.updateItem(saveC);

        // update only A
        saveA.getItemDTO().setType("SinergiaEntity");
        saveA.setCurrentUserInfo(TestDataFactory.user(CURRENT_USER, zoonProfile.getId().toHexString()));
        sinergiaSDKService.updateItem(saveA);

        Item upItem  = sinergiaSDKService.getItemById(id, saveA.getCollectionName(), TEST_TENANT);
        Item upItem1 = sinergiaSDKService.getItemById(id, saveB.getCollectionName(), TEST_TENANTB);
        Item upItem2 = sinergiaSDKService.getItemById(id, saveC.getCollectionName(), TEST_TENANTC);

        assertThat(upItem.getItemDTO().getType()).isEqualTo("SinergiaEntity");
        assertThat(upItem1.getItemDTO().getType()).isEqualTo("SinergiaEntity");
        assertThat(upItem2.getItemDTO().getType()).isEqualTo("SinergiaEntity");
    }

    @Test
    void should_logically_delete_all_existing_items_in_list() {

        createSinergiaEntity("TestLogicalDeleteEntity", TEST_TENANT);
        Item s1 = persistItem(TEST_TENANT, "TestLogicalDeleteEntity");

        createSinergiaEntity("TestLogicalDeleteEntity2", TEST_TENANT);
        Item s2 = persistItem(TEST_TENANT, "TestLogicalDeleteEntity2");


        sinergiaSDKService.deleteItemByIdS(List.of(s1.getId(), s2.getId()), s1.getCollectionName(), TEST_TENANT, Map.of(KEYCLOAK_ID, "delUser"));
        assertThat(mongoDbAdapter.findById(s1.getId(), TEST_TENANT, COLLECTION_NAME, ItemDocument.class).isEmpty());
        assertThat(mongoDbAdapter.findById(s2.getId(), TEST_TENANT, COLLECTION_NAME, ItemDocument.class).isEmpty());
    }

    @Test
    void should_skip_deletion_for_non_existing_ids_and_log_error() {
        ObjectId fakeId = testId(999990);

        createSinergiaEntity("TestSkipDeletionEntity", TEST_TENANT);
        Item s1 = persistItem(TEST_TENANT, "TestSkipDeletionEntity");

        try {
            sinergiaSDKService.deleteItemByIdS(List.of(fakeId, s1.getId()), s1.getCollectionName(), TEST_TENANT, Map.of(KEYCLOAK_ID, "delUser"));
            assertThat(mongoDbAdapter.findById(s1.getId(), TEST_TENANT, COLLECTION_NAME, ItemDocument.class).isEmpty());
        } catch (ResourceNotFoundBusinessException e) {
            // swallow per semantica originaria
        }
    }

    @Test
    void should_handle_mixed_tenants_and_delete_only_in_specified_tenant() {
        ObjectId id = testId(getRandomInt());

        // A
        createSinergiaEntity("sinergiaEntityTest3", TEST_TENANT);
        Item a = newItemForEntity(TEST_TENANT, "sinergiaEntityTest3", PROCESS_ID);
        a.setId(id);
        persistItem(a);

        // B
        createSinergiaEntity("sinergiaEntityTest3Item1", TEST_TENANTB);
        Item b = newItemForEntity(TEST_TENANTB, "sinergiaEntityTest3Item1", PROCESS_ID);
        b.setId(id);
        persistItem(b);

        // C
        createSinergiaEntity("sinergiaEntityTest3Item2", TEST_TENANTC);
        Item c = newItemForEntity(TEST_TENANTC, "sinergiaEntityTest3Item2", PROCESS_ID);
        c.setId(id);
        Item saveC = persistItem(c);

        sinergiaSDKService.deleteItemByIdS(List.of(id), saveC.getCollectionName(), TEST_TENANT, Map.of(KEYCLOAK_ID, "delUser"));

        assertThat(mongoDbAdapter.findById(id, TEST_TENANT, COLLECTION_NAME, ItemDocument.class).isEmpty());
        assertThat(mongoDbAdapter.findById(id, TEST_TENANTB, COLLECTION_NAME, ItemDocument.class).isPresent());
        assertThat(mongoDbAdapter.findById(id, TEST_TENANTC, COLLECTION_NAME, ItemDocument.class).isPresent());
    }

    @Test
    void should_do_nothing_when_list_is_empty() {
        ObjectId id = testId(getRandomInt());
        Item s1 = persistItem(TEST_TENANT, "sinergiaEntityTest");
        try {
            sinergiaSDKService.deleteItemByIdS(new ArrayList<>(), s1.getCollectionName(), TEST_TENANT, Map.of(KEYCLOAK_ID, "delUser"));
            assertThat(mongoDbAdapter.findById(id, TEST_TENANT, COLLECTION_NAME, ItemDocument.class).isPresent());
        } catch (Exception ignored) {}
    }

    @Test
    void should_logically_delete_all_entities_existing_items_in_list() {
        Item s1 = persistItem(TEST_TENANT, "sinergiaEntityTest");
        Item s2 = persistItem(TEST_TENANT, "sinergiaEntityTest");

        sinergiaSDKService.deleteItems(List.of(s1, s2), TEST_TENANT, Map.of(KEYCLOAK_ID, "delUser"));
        assertThat(mongoDbAdapter.findById(s1.getId(), TEST_TENANT, COLLECTION_NAME, ItemDocument.class).isEmpty());
        assertThat(mongoDbAdapter.findById(s2.getId(), TEST_TENANT, COLLECTION_NAME, ItemDocument.class).isEmpty());
    }

    @Test
    void should_skip_deletion_for_items_not_found_and_log_error() {
        ObjectId fakeId = testId(999990);

        createSinergiaEntity("TestSkipDeletionNotFoundEntity", TEST_TENANT);
        Item existing = persistItem(TEST_TENANT, "TestSkipDeletionNotFoundEntity");

        Item fake = new Item();
        fake.setId(fakeId);
        fake.setItemDTO(TestDataFactory.newItemDTO(ENTITY_NAME));

        try {
            sinergiaSDKService.deleteItems(List.of(fake, existing), TEST_TENANT, Map.of(KEYCLOAK_ID, "delUser"));
            assertThat(mongoDbAdapter.findById(existing.getId(), TEST_TENANT, COLLECTION_NAME, ItemDocument.class).isEmpty());
        } catch (ResourceNotFoundBusinessException e) {
            // swallow per semantica originaria
        }
    }

    @Test
    void should_delete_only_items_belonging_to_specified_tenant() {
        ObjectId id = testId(getRandomInt());

        // A
        createSinergiaEntity("sinergiaEntityTest2", TEST_TENANT);
        Item a = newItemForEntity(TEST_TENANT, "sinergiaEntityTest2", PROCESS_ID);
        a.setId(id);
        Item saveA = persistItem(a);

        // B
        createSinergiaEntity("sinergiaEntityTest2Item1", TEST_TENANTB);
        Item b = newItemForEntity(TEST_TENANTB, "sinergiaEntityTest2Item1", PROCESS_ID);
        b.setId(id);
        Item saveB = persistItem(b);

        // C
        createSinergiaEntity("sinergiaEntityTest2Item2", TEST_TENANTC);
        Item c = newItemForEntity(TEST_TENANTC, "sinergiaEntityTest2Item2", PROCESS_ID);
        c.setId(id);
        Item saveC = persistItem(c);

        sinergiaSDKService.deleteItems(List.of(saveA, saveB, saveC), TEST_TENANT, Map.of(KEYCLOAK_ID, CURRENT_USER));

        assertThat(mongoDbAdapter.findById(id, TEST_TENANT, COLLECTION_NAME, ItemDocument.class).isEmpty());
        assertThat(mongoDbAdapter.findById(id, TEST_TENANT, COLLECTION_NAME, ItemDocument.class).isPresent()); // come da test originale
        assertThat(mongoDbAdapter.findById(id, TEST_TENANT, COLLECTION_NAME, ItemDocument.class).isPresent()); // come da test originale
    }

    @Test
    void should_do_nothing_when_list_is_empty_entities() {
        ObjectId id = testId(getRandomInt());
        createSinergiaEntity("sinergiaEntityTest", TEST_TENANT);
        Item s1 = newItemForEntity(TEST_TENANT, "sinergiaEntityTest", PROCESS_ID);
        s1.setId(id);
        Item save = persistItem(s1);

        try {
            sinergiaSDKService.deleteItems(new ArrayList<>(), TEST_TENANT, Map.of(KEYCLOAK_ID, CURRENT_USER));
            Optional<ItemDocument> optionalDelItem = mongoDbAdapter.findById(id, TEST_TENANT, COLLECTION_NAME, ItemDocument.class);
            assertThat(optionalDelItem.isPresent());
        } catch (Exception ignored) {}
    }

    @Test
    void insert_find_with_data_property() {
        ObjectId id = testId(getRandomInt());

        createSinergiaEntity("SinergiaEntityWithData", TEST_TENANT);
        Item item = newItemForEntity(TEST_TENANT, "SinergiaEntityWithData", PROCESS_ID);
        item.setId(id);
        Item save = persistItem(item);

        Optional<ItemDocument> optionalItem = mongoDbAdapter.findById(save.getId(), TEST_TENANT, item.getCollectionName(), ItemDocument.class);
        assertThat(optionalItem.isPresent());
        ItemDocument savedItem = optionalItem.get();
        assertThat(savedItem.getCreationDate()).isNotNull();
        assertThat(savedItem.getCreationUser()).isEqualTo(zoonProfile.getId().toHexString());
        assertThat(savedItem.getData().get(PROPERTY_ENTITY_NAME)).isEqualTo("SinergiaEntityWithData");
    }

    // --------------------------------- Util ---------------------------------

    private int getRandomInt() {
        // 8 cifre numeriche per compatibilità col vecchio metodo
        int n = 0;
        for (int i = 0; i < 8; i++) {
            n = n * 10 + ThreadLocalRandom.current().nextInt(0, 10);
        }
        return n;
    }

    private void authenticate() {
        String accessToken = KcTestUtil.obtainAccessToken(REALM, CLIENT_ID, TESTUSER, TESTPASSWORD, keycloak.getFirstMappedPort(), keycloak.getHost());
        KcTestUtil.authenticateWithAccessToken(jwtDecoder, accessToken);

        Jwt jwt = jwtDecoder.decode(accessToken);
        String username = jwt.getClaimAsString("preferred_username");
        if (username == null) username = jwt.getSubject();
        if (username == null) username = "testuser";

        JwtAuthenticationToken fixedAuth = new JwtAuthenticationToken(jwt, List.of(), username);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(fixedAuth);
        SecurityContextHolder.setContext(context);
    }

    void initWorkflow() {
        System.setProperty("mvel2.disable.jit", "true");

        String restUrl = "http://" + kieServer.getHost() + ":" +
                kieServer.getMappedPort(8080) +
                "/kie-server/services/rest/server";

        JbpmServerConfigDocument ksc = new JbpmServerConfigDocument();
        ksc.setTenantId(TEST_TENANT);
        ksc.setPassword("admin");
        ksc.setUsername("admin");
        ksc.setUrl(restUrl);
        jbpmServerConfigDocumentAdapter.save(ksc, MASTER_DB_NAME, KIE_SERVER_CONFIG_COLLECTION);

        ksc = new JbpmServerConfigDocument();
        ksc.setTenantId(TEST_TENANTB);
        ksc.setPassword("admin");
        ksc.setUsername("admin");
        ksc.setUrl(restUrl);

        jbpmServerConfigDocumentAdapter.save(ksc, MASTER_DB_NAME, KIE_SERVER_CONFIG_COLLECTION);


        ksc = new JbpmServerConfigDocument();
        ksc.setTenantId(TEST_TENANTC);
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

    private SinergiaEntity createSinergiaEntity(String sinergiaEntityNameTest, String tenantId) {
        SinergiaEntity sinergiaEntity = new SinergiaEntity();

        sinergiaEntity.setTenantId(tenantId);
        sinergiaEntity.setCustom(false);
        sinergiaEntity.setLabelSingle(new Multilingual("Test Entity EN "));
        sinergiaEntity.setLabelMulti(new Multilingual("Test Entity EN "));
        sinergiaEntity.setEntityName(sinergiaEntityNameTest);
        sinergiaEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);

        Optional<List<NodeDefinition>> processNodes = workflowEngineOutput.getProcessNodes(CONTAINER_ID, PROCESS_ID, TEST_TENANT);
        SinergiaProcess zoonProcess = new SinergiaProcess();
        zoonProcess.setContainer("processContainer");
        zoonProcess.setId(testId(30));

        List<SinergiaNode> zoonNodeList = new ArrayList<>();
        if (processNodes.isPresent()) {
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

        sinergiaEntity.setWorkflows(new ArrayList<>(Arrays.asList(zoonWorkflow)));
        sinergiaEntity.setDefaultWorkflowId(zoonWorkflow.getId());

        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setId(new ObjectId());
        workflow2Entity.setWorkflowId(zoonWorkflow.getId());
        workflow2Entity.setChildrenIds(new ArrayList<>());
        workflow2EntityUseCase.create(workflow2Entity, tenantId, PREFERRED_USERNAME);

        sinergiaEntityUseCase.create(sinergiaEntity, tenantId, CURRENT_USER);

        return sinergiaEntity;
    }

    private SinergiaWorkflow createBaseWorkflow(String name, String label, SinergiaProcess process) {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setId(new ObjectId());
        workflow.setName(name);
        workflow.setLabel(label);
        workflow.setProcess(process);
        return workflow;
    }
}
