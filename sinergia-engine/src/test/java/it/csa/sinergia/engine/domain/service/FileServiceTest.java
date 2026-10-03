package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Workflow2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.WorkflowEngineOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbFileManagementAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl.FileDTO;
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
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.gridfs.GridFsResource;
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
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.KIE_SERVER_CONFIG_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;
import static org.assertj.core.api.Assertions.assertThat;

@Slf4j
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FileServiceTest extends TestContainersManagerLight {

    @Autowired
    FileService fileService;
    
    @Autowired
    private MongoDbAdapter<ItemDocument> mongoDbAdapter;

    @Autowired
    private SinergiaSDKService sinergiaSDKService;

    @Autowired
    MongoDbFileManagementAdapter mongoDbFileManagementAdapter;

    @Autowired
    private AssetService assetService;

    @Autowired
    private SinergiaEntityService sinergiaEntityService;

    @Autowired
    private Workflow2EntityUseCase workflow2EntityUseCase;

    @Autowired
    private MongoDbAdapter<JbpmServerConfigDocument> jbpmServerConfigDocumentAdapter;

    @Autowired
    private WorkflowEngineOutputPort workflowEngineOutput;

    KieServicesClient kieClient;

    public static final String PREFERRED_USERNAME = "preferred_username";

    private static final String COLLECTION_NAME = "assetFileTestEntityInstances";

    private static final String ENTITY_NAME = "assetFileTestEntity";

    private static final String TENANT_ID = "SinergiaTenantTest";
    private static final String CONTAINER_ID = "holiday_1.0";
    private static final String PROCESS_ID = "SinergiaPOC.HolidayReq";

    private File getTextFileFromResource(){
        try {
            return ResourceUtils.getFile("classpath:test.txt");
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    private File getPdfFileFromResource(){
        try {
            return ResourceUtils.getFile("classpath:test.pdf");
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    @BeforeAll
    void setup() {
        initWorkflow();
        ObjectId idp1 = testId(getRandomInt());
        ObjectId idp2 = testId(getRandomInt());
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setTenantId(TENANT_ID);
        sinergiaEntity.setCustom(false);
        sinergiaEntity.setLabelSingle(new Multilingual("Test Entity EN ") );
        sinergiaEntity.setLabelMulti(new Multilingual("Test Entity EN "));
        sinergiaEntity.setEntityName(ENTITY_NAME);
        sinergiaEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);

        SinergiaProcess zoonProcess = new SinergiaProcess();
        zoonProcess.setContainer("processContainer");
        zoonProcess.setId(testId(30));
        zoonProcess.setContainer(CONTAINER_ID);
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
        workflow2EntityUseCase.create(workflow2Entity, TENANT_ID, PREFERRED_USERNAME);

        sinergiaEntityService.create(sinergiaEntity, TENANT_ID, PREFERRED_USERNAME);
    }

    @Test
    void uploadFile_Ok() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object>  response = null;
            String fileType = "txt";

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType(fileType);
            fileModel.setDescription("text file");
            fileModel.setTenantId(TENANT_ID);

            response = fileService.uploadFile(fileModel);
            assertThat(response).isNotNull();
            LinkedHashMap<String, Object> resources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            assertThat(resources).isNotNull();
            assertThat(upload).isNotNull();
            assertThat(upload.get(NAME)).isEqualTo(file.getName());
            assertThat(upload.get(TEMP_FILE)).isNotNull();
            assertThat(resources.get(PROPERTY_FILE_EXTENSION)).isEqualTo("."+fileType);
            assertThat(resources.get(PROPERTY_ORIGINAL_FILE_NAME)).isEqualTo(file.getName());
            assertThat(upload.get(CONTENT_TYPE)).isEqualTo("text/plain");
            assertThat(upload.get(MIME_TYPE)).isEqualTo("text");
            assertThat((Long) upload.get(SIZE)>0);
            assertThat((Long) resources.get(PROPERTY_FILE_SIZE)>0);
            assertThat((Long) resources.get(PROPERTY_FILE_SIZE_USER_FRIENDLY)>0);

        }
        catch (Exception e) {
            log.error(e.getMessage(),e);
            assertThat(false).isTrue();
        }

    }

    @Test
    void uploadFile_withThumbnail_Ok() {
        try {
            File file = getPdfFileFromResource();
            LinkedHashMap<String, Object>  response = null;
            String fileType = "pdf";

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType(fileType);
            fileModel.setDescription("pdf file");
            fileModel.setTenantId(TENANT_ID);

            response = fileService.uploadFile(fileModel);
            assertThat(response).isNotNull();
            LinkedHashMap<String, Object> resources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            assertThat(resources).isNotNull();
            assertThat(upload).isNotNull();
            assertThat(upload.get(NAME)).isEqualTo(file.getName());
            assertThat(upload.get(TEMP_FILE)).isNotNull();
            assertThat(resources.get(PROPERTY_FILE_EXTENSION)).isEqualTo("."+fileType);
            assertThat(resources.get(PROPERTY_ORIGINAL_FILE_NAME)).isEqualTo(file.getName());
            assertThat((Long) upload.get(SIZE)>0);
            assertThat((Long) resources.get(PROPERTY_FILE_SIZE)>0);
            assertThat((Long) resources.get(PROPERTY_FILE_SIZE_USER_FRIENDLY)>0);

            GridFsResource saved = (GridFsResource) mongoDbFileManagementAdapter.getFileById((ObjectId) upload.get(ID), TENANT_ID).get();
            assertThat(saved.getGridFSFile().getMetadata().get("thumbnailId")).isNotNull();
            assertThat(saved.getGridFSFile().getMetadata().get("thumbnailId").toString()).isNotBlank();
        }
        catch (Exception e) {
            log.error(e.getMessage(),e);
            assertThat(false).isTrue();
        }

    }

    @Test
    void uploadFile_FileModel_Null() {

        Assertions.assertThatThrownBy(() -> fileService.uploadFile(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void insert_find_update_with_data_property() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response = null;
            String fileType = "txt";

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType(fileType);
            fileModel.setDescription("text file");
            fileModel.setTenantId(TENANT_ID);

            response = fileService.uploadFile(fileModel);

            Item item = new Item();
            item.setContainerId(CONTAINER_ID);
            item.setTenantId(TENANT_ID);
            item.setProcessId(PROCESS_ID);
            ItemDTO itemDTO = new ItemDTO();
            ItemPermissionsDTO permissions = new ItemPermissionsDTO();
            List<ItemActionDTO> actions = new ArrayList<>();
            List<String> list = new ArrayList<>();
            list.add("exemple1");
            list.add("exemple2");
            LinkedHashMap<String, List<String>> reqiredAsset = new LinkedHashMap<>();
            reqiredAsset.put("key1", list);
            ItemActionDTO itemAction = new ItemActionDTO();
            itemAction.setActionType("at1");
            actions.add(itemAction);
            permissions.addAddable("addable");
            itemDTO.setType("sinergiaDoc");
            itemDTO.setActions(actions);
            itemDTO.setRequiredAsset(reqiredAsset);
            LinkedHashMap<String, Object> data = new LinkedHashMap<>();
            data.put(PROPERTY_ENTITY_NAME, ENTITY_NAME);
            LinkedHashMap<String, Object> resources = new LinkedHashMap<>();
            LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            resources.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, fileResources.get(PROPERTY_FILE_SIZE_USER_FRIENDLY));
            resources.put(PROPERTY_ORIGINAL_FILE_NAME, file.getName());
            resources.put(PROPERTY_FILE_EXTENSION, fileResources.get(PROPERTY_FILE_EXTENSION));
            resources.put(MIME_TYPE, upload.get(MIME_TYPE));
            resources.put(PROPERTY_FILE_SIZE, fileResources.get(PROPERTY_FILE_SIZE));
            resources.put(PROPERTY_ENCODING, upload.get(CONTENT_TYPE));
            resources.put(PROPERTY_RESOURCES_ID, upload.get(ID));
            resources.put(PROPERTY_DESCRIPTION, null);
            resources.put(PROPERTY_EXTERNAL_LINK, null);
            data.put(RESOURCES, resources);
            itemDTO.setData(data);
            itemDTO.setPermissions(permissions);

            item.setCurrentUserInfo(Map.of(PREFERRED_USERNAME, "testUser", CURRENT_PROFILE, new ObjectId().toHexString()));
            item.setTenantId(TENANT_ID);
            item.setItemDTO(itemDTO);

            Item save = sinergiaSDKService.createItem(item, Map.of());
            assertThat(save).isNotNull();
            assertThat(save.getId()).isNotNull();

            ObjectId randomId = testId(getRandomInt());
            LinkedHashMap<String, Object> resourcesUpdate = new LinkedHashMap<>();
            resourcesUpdate.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, 100);
            resourcesUpdate.put(PROPERTY_ORIGINAL_FILE_NAME, "fileNameUpdated");
            resourcesUpdate.put(PROPERTY_FILE_EXTENSION, ".pdf");
            resourcesUpdate.put(MIME_TYPE, "MIME_TYPE_updated");
            resourcesUpdate.put(PROPERTY_FILE_SIZE, 101);
            resourcesUpdate.put(PROPERTY_ENCODING, "CONTENT_TYPE_updated");
            resourcesUpdate.put(PROPERTY_RESOURCES_ID, randomId);
            resourcesUpdate.put(PROPERTY_DESCRIPTION, null);
            resourcesUpdate.put(PROPERTY_EXTERNAL_LINK, null);

            UpdateResult resp = mongoDbAdapter.replaceFieldValue(save.getId(), DATA + RESOURCES, resourcesUpdate, null, null, TENANT_ID, item.getCollectionName(), "testUser");

            Optional<ItemDocument> optionalItem = mongoDbAdapter.findById(save.getId(), TENANT_ID, item.getCollectionName(), ItemDocument.class);
            assertThat(optionalItem.isPresent());
            LinkedHashMap<String, Object> resourcesUpdated = (LinkedHashMap<String, Object>) optionalItem.get().getData().get(RESOURCES);
            assertThat(resourcesUpdated.get(PROPERTY_FILE_SIZE_USER_FRIENDLY)).isEqualTo(100);
            assertThat(resourcesUpdated.get(PROPERTY_ORIGINAL_FILE_NAME)).isEqualTo("fileNameUpdated");
            assertThat(resourcesUpdated.get(PROPERTY_FILE_EXTENSION)).isEqualTo(".pdf");
            assertThat(resourcesUpdated.get(MIME_TYPE)).isEqualTo("MIME_TYPE_updated");
            assertThat(resourcesUpdated.get(PROPERTY_FILE_SIZE)).isEqualTo(101);
            assertThat(resourcesUpdated.get(PROPERTY_ENCODING)).isEqualTo("CONTENT_TYPE_updated");
            assertThat(resourcesUpdated.get(PROPERTY_RESOURCES_ID)).isEqualTo(randomId);
        }
        catch (Exception e) {
            log.error(e.getMessage(),e);
            assertThat(false).isTrue();
        }

    }

    @Test
    void downloadFile_OK_VersionNotNull() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response = null;
            String fileType = "txt";
            String version = "2.3";

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType(fileType);
            fileModel.setDescription("text file");
            fileModel.setTenantId(TENANT_ID);
            fileModel.setVersionNumber(version);

            response = fileService.uploadFile(fileModel);

            Item item = new Item();
            item.setContainerId(CONTAINER_ID);
            item.setTenantId(TENANT_ID);
            item.setProcessId(PROCESS_ID);
            ItemDTO itemDTO = new ItemDTO();
            ItemPermissionsDTO permissions = new ItemPermissionsDTO();
            List<ItemActionDTO> actions = new ArrayList<>();
            List<String> list = new ArrayList<>();
            list.add("exemple1");
            list.add("exemple2");
            LinkedHashMap<String, List<String>> reqiredAsset = new LinkedHashMap<>();
            reqiredAsset.put("key1", list);
            ItemActionDTO itemAction = new ItemActionDTO();
            itemAction.setActionType("at1");
            actions.add(itemAction);
            permissions.addAddable("addable");
            itemDTO.setType("sinergiaDoc");
            itemDTO.setActions(actions);
            itemDTO.setRequiredAsset(reqiredAsset);
            LinkedHashMap<String, Object> data = new LinkedHashMap<>();
            data.put(PROPERTY_ENTITY_NAME, ENTITY_NAME);
            LinkedHashMap<String, Object> resources = new LinkedHashMap<>();
            LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            resources.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, fileResources.get(PROPERTY_FILE_SIZE_USER_FRIENDLY));
            resources.put(PROPERTY_ORIGINAL_FILE_NAME, file.getName());
            resources.put(PROPERTY_FILE_EXTENSION, fileResources.get(PROPERTY_FILE_EXTENSION));
            resources.put(MIME_TYPE, upload.get(MIME_TYPE));
            resources.put(PROPERTY_FILE_SIZE, fileResources.get(PROPERTY_FILE_SIZE));
            resources.put(PROPERTY_ENCODING, upload.get(CONTENT_TYPE));
            resources.put(PROPERTY_RESOURCES_ID, upload.get(ID));
            resources.put(PROPERTY_DESCRIPTION, null);
            resources.put(PROPERTY_EXTERNAL_LINK, null);
            data.put(RESOURCES, resources);
            itemDTO.setData(data);
            itemDTO.setPermissions(permissions);
            item.setCurrentUserInfo(Map.of(PREFERRED_USERNAME, "testUser", CURRENT_PROFILE, new ObjectId().toHexString()));
            item.setTenantId(TENANT_ID);
            item.setItemDTO(itemDTO);

            Item save = sinergiaSDKService.createItem(item, Map.of());
            assertThat(save).isNotNull();
            assertThat(save.getId()).isNotNull();
            fileModel.setItemId(save.getId().toString());
            mongoDbFileManagementAdapter.replaceMetadataFieldValue((ObjectId) upload.get(ID),"itemId",save.getId().toString(),TENANT_ID);



            FileDTO respDownload = fileService.downloadFile(save.getId().toString(), version, TENANT_ID);
            assertThat(respDownload).isNotNull();
            assertThat(respDownload.getName()).isEqualTo(file.getName());
            assertThat(respDownload.getExtension()).isEqualTo(fileType);
            assertThat(respDownload.getFileContent()).isNotNull();

        }
        catch (Exception e) {
            log.info(e.getMessage(),e);
            assertThat(false).isTrue();

        }


    }

    @Test
    void downloadFile_KO_VersionNotNull() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response = null;
            String fileType = "txt";
            String version = "2.3";

            FileDTO respDownload = null;

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType(fileType);
            fileModel.setDescription("text file");
            fileModel.setTenantId(TENANT_ID);
            fileModel.setVersionNumber(version);

            response = fileService.uploadFile(fileModel);

            Item item = new Item();
            item.setContainerId(CONTAINER_ID);
            item.setTenantId(TENANT_ID);
            item.setProcessId(PROCESS_ID);
            ItemDTO itemDTO = new ItemDTO();
            ItemPermissionsDTO permissions = new ItemPermissionsDTO();
            List<ItemActionDTO> actions = new ArrayList<>();
            List<String> list = new ArrayList<>();
            list.add("exemple1");
            list.add("exemple2");
            LinkedHashMap<String, List<String>> reqiredAsset = new LinkedHashMap<>();
            reqiredAsset.put("key1", list);
            ItemActionDTO itemAction = new ItemActionDTO();
            itemAction.setActionType("at1");
            actions.add(itemAction);
            permissions.addAddable("addable");
            itemDTO.setType("sinergiaDoc");
            itemDTO.setActions(actions);
            itemDTO.setRequiredAsset(reqiredAsset);
            LinkedHashMap<String, Object> data = new LinkedHashMap<>();
            data.put(PROPERTY_ENTITY_NAME, ENTITY_NAME);
            LinkedHashMap<String, Object> resources = new LinkedHashMap<>();
            LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
            LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
            resources.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, fileResources.get(PROPERTY_FILE_SIZE_USER_FRIENDLY));
            resources.put(PROPERTY_ORIGINAL_FILE_NAME, file.getName());
            resources.put(PROPERTY_FILE_EXTENSION, fileResources.get(PROPERTY_FILE_EXTENSION));
            resources.put(MIME_TYPE, upload.get(MIME_TYPE));
            resources.put(PROPERTY_FILE_SIZE, fileResources.get(PROPERTY_FILE_SIZE));
            resources.put(PROPERTY_ENCODING, upload.get(CONTENT_TYPE));
            resources.put(PROPERTY_RESOURCES_ID, upload.get(ID));
            resources.put(PROPERTY_DESCRIPTION, null);
            resources.put(PROPERTY_EXTERNAL_LINK, null);
            data.put(RESOURCES, resources);
            itemDTO.setData(data);
            itemDTO.setPermissions(permissions);
            item.setCurrentUserInfo(Map.of(PREFERRED_USERNAME, "testUser", CURRENT_PROFILE, new ObjectId().toHexString()));
            item.setTenantId(TENANT_ID);
            item.setItemDTO(itemDTO);

            Item save = sinergiaSDKService.createItem(item, Map.of());
            assertThat(save).isNotNull();
            assertThat(save.getId()).isNotNull();
            fileModel.setItemId(save.getId().toString());
            mongoDbFileManagementAdapter.replaceMetadataFieldValue((ObjectId) upload.get(ID),"itemId",save.getId().toString(),TENANT_ID);


            Assertions.assertThatThrownBy(() -> fileService.downloadFile(save.getId().toString(), "99.99", TENANT_ID))
                    .isInstanceOf(ResourceNotFoundBusinessException.class);

        }
        catch (Exception e) {
            log.info(e.getMessage(),e);
            assertThat(false).isTrue();

        }
    }

    @Test
    void downloadFile_OK_VersionNull() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response1 = null;
            String fileType = "txt";

            FileModel fileModel1 = new FileModel();
            fileModel1.setContent(new FileInputStream(file));
            fileModel1.setFileName("filename 1");
            fileModel1.setFileType(fileType);
            fileModel1.setTenantId(TENANT_ID);
            fileModel1.setVersionNumber("1.3");

            response1 = fileService.uploadFile(fileModel1);

            FileModel fileModel2 = new FileModel();
            fileModel2.setContent(new FileInputStream(file));
            fileModel2.setFileName("filename 2");
            fileModel2.setFileType(fileType);
            fileModel2.setTenantId(TENANT_ID);
            fileModel2.setIncreaseType("major");

            FileModel fileModel3 = new FileModel();
            fileModel3.setContent(new FileInputStream(file));
            fileModel3.setFileName(file.getName());
            fileModel3.setFileType(fileType);
            fileModel3.setTenantId(TENANT_ID);
            fileModel3.setIncreaseType("minor");

            Item item = new Item();
            item.setContainerId(CONTAINER_ID);
            item.setTenantId(TENANT_ID);
            item.setProcessId(PROCESS_ID);

            ItemDTO itemDTO = new ItemDTO();
            ItemPermissionsDTO permissions = new ItemPermissionsDTO();
            List<ItemActionDTO> actions = new ArrayList<>();
            List<String> list = new ArrayList<>();
            list.add("exemple1");
            list.add("exemple2");
            LinkedHashMap<String, List<String>> reqiredAsset = new LinkedHashMap<>();
            reqiredAsset.put("key1", list);
            ItemActionDTO itemAction = new ItemActionDTO();
            itemAction.setActionType("at1");
            actions.add(itemAction);
            permissions.addAddable("addable");
            itemDTO.setType("sinergiaDoc");
            itemDTO.setActions(actions);
            itemDTO.setRequiredAsset(reqiredAsset);
            LinkedHashMap<String, Object> data = new LinkedHashMap<>();
            data.put(PROPERTY_ENTITY_NAME, ENTITY_NAME);
            LinkedHashMap<String, Object> resources1 = new LinkedHashMap<>();
            LinkedHashMap<String, Object> fileResources1 = (LinkedHashMap<String, Object>) response1.get(RESOURCES);
            LinkedHashMap<String, Object> upload1 = (LinkedHashMap<String, Object>) response1.get(UPLOAD);
            resources1.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, fileResources1.get(PROPERTY_FILE_SIZE_USER_FRIENDLY));
            resources1.put(PROPERTY_ORIGINAL_FILE_NAME, file.getName());
            resources1.put(PROPERTY_FILE_EXTENSION, fileResources1.get(PROPERTY_FILE_EXTENSION));
            resources1.put(MIME_TYPE, upload1.get(MIME_TYPE));
            resources1.put(PROPERTY_FILE_SIZE, fileResources1.get(PROPERTY_FILE_SIZE));
            resources1.put(PROPERTY_ENCODING, upload1.get(CONTENT_TYPE));
            resources1.put(PROPERTY_RESOURCES_ID, upload1.get(ID));
            resources1.put(PROPERTY_DESCRIPTION, null);
            resources1.put(PROPERTY_EXTERNAL_LINK, null);
            data.put(RESOURCES, resources1);
            itemDTO.setData(data);
            itemDTO.setPermissions(permissions);
            item.setCurrentUserInfo(Map.of(PREFERRED_USERNAME, "testUser", CURRENT_PROFILE, new ObjectId().toHexString()));
            item.setTenantId(TENANT_ID);
            item.setItemDTO(itemDTO);

            Item save = sinergiaSDKService.createItem(item, Map.of());
            assertThat(save).isNotNull();
            assertThat(save.getId()).isNotNull();
            fileModel1.setItemId(save.getId().toString());
            mongoDbFileManagementAdapter.replaceMetadataFieldValue((ObjectId) upload1.get(ID),"itemId",save.getId().toString(),TENANT_ID);
            fileModel2.setItemId(save.getId().toString());
            fileModel3.setItemId(save.getId().toString());

            assetService.uploadAssetNewVersion(fileModel2, COLLECTION_NAME);
            assetService.uploadAssetNewVersion(fileModel3,COLLECTION_NAME);

            FileDTO respDownload = fileService.downloadFile(save.getId().toString(), null, TENANT_ID);
            assertThat(respDownload).isNotNull();
            assertThat(respDownload.getName()).isEqualTo(fileModel3.getFileName());
            assertThat(respDownload.getExtension()).isEqualTo(fileType);
            assertThat(respDownload.getFileContent()).isNotNull();


        }
        catch (Exception e) {
            log.info(e.getMessage(),e);
            assertThat(false).isTrue();

        }


    }

    @Test
    void downloadFile_KO_VersionNull() {
        Assertions.assertThatThrownBy(() -> fileService.downloadFile(getRandomString(), null, TENANT_ID))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void downloadFile_KO_ItemNull() {

        Assertions.assertThatThrownBy(() -> fileService.downloadFile(null, null, TENANT_ID))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void downloadMultiFile_KO_ItemsNull() {

        Assertions.assertThatThrownBy(() -> fileService.downloadMultiFile(null, TENANT_ID))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void downloadMultiFile_KO_ItemsNotExists() {

        String entityIds = getRandomString()+","+getRandomString();

        Assertions.assertThatThrownBy(() -> fileService.downloadMultiFile(entityIds, TENANT_ID))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void downloadMultiFile_OK_VersionNull() {
        try {
            File file = getTextFileFromResource();
            LinkedHashMap<String, Object> response1 = null;
            LinkedHashMap<String, Object> response2 = null;
            LinkedHashMap<String, Object> response3 = null;
            String fileType = "txt";

            FileModel fileModel1 = new FileModel();
            fileModel1.setContent(new FileInputStream(file));
            fileModel1.setFileName("filename 1");
            fileModel1.setFileType(fileType);
            fileModel1.setTenantId(TENANT_ID);
            fileModel1.setVersionNumber("1.3");

            response1 = fileService.uploadFile(fileModel1);

            FileModel fileModel2 = new FileModel();
            fileModel2.setContent(new FileInputStream(file));
            fileModel2.setFileName("filename 2");
            fileModel2.setFileType(fileType);
            fileModel2.setTenantId(TENANT_ID);
            response2 = fileService.uploadFile(fileModel2);

            FileModel fileModel3 = new FileModel();
            fileModel3.setContent(new FileInputStream(file));
            fileModel3.setFileName(file.getName());
            fileModel3.setFileType(fileType);
            fileModel3.setTenantId(TENANT_ID);
            response3 = fileService.uploadFile(fileModel3);

            Item item1 = new Item();
            item1.setContainerId(CONTAINER_ID);
            item1.setTenantId(TENANT_ID);
            item1.setProcessId(PROCESS_ID);
            ItemDTO itemDTO1 = new ItemDTO();
            ItemPermissionsDTO permissions = new ItemPermissionsDTO();
            List<ItemActionDTO> actions = new ArrayList<>();
            List<String> list = new ArrayList<>();
            list.add("exemple1");
            list.add("exemple2");
            LinkedHashMap<String, List<String>> reqiredAsset = new LinkedHashMap<>();
            reqiredAsset.put("key1", list);
            ItemActionDTO itemAction = new ItemActionDTO();
            itemAction.setActionType("at1");
            actions.add(itemAction);
            permissions.addAddable("addable");
            itemDTO1.setType("String");
            itemDTO1.setActions(actions);
            itemDTO1.setRequiredAsset(reqiredAsset);
            LinkedHashMap<String, Object> data = new LinkedHashMap<>();
            data.put(PROPERTY_ENTITY_NAME, ENTITY_NAME);
            LinkedHashMap<String, Object> resources1 = new LinkedHashMap<>();
            LinkedHashMap<String, Object> fileResources1 = (LinkedHashMap<String, Object>) response1.get(RESOURCES);
            LinkedHashMap<String, Object> upload1 = (LinkedHashMap<String, Object>) response1.get(UPLOAD);
            resources1.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, fileResources1.get(PROPERTY_FILE_SIZE_USER_FRIENDLY));
            resources1.put(PROPERTY_ORIGINAL_FILE_NAME, file.getName());
            resources1.put(PROPERTY_FILE_EXTENSION, fileResources1.get(PROPERTY_FILE_EXTENSION));
            resources1.put(MIME_TYPE, upload1.get(MIME_TYPE));
            resources1.put(PROPERTY_FILE_SIZE, fileResources1.get(PROPERTY_FILE_SIZE));
            resources1.put(PROPERTY_ENCODING, upload1.get(CONTENT_TYPE));
            resources1.put(PROPERTY_RESOURCES_ID, upload1.get(ID));
            resources1.put(PROPERTY_DESCRIPTION, null);
            resources1.put(PROPERTY_EXTERNAL_LINK, null);
            data.put(RESOURCES, resources1);
            itemDTO1.setData(data);
            itemDTO1.setPermissions(permissions);
            item1.setCurrentUserInfo(Map.of(PREFERRED_USERNAME, "testUser", CURRENT_PROFILE, new ObjectId().toHexString()));
            item1.setTenantId(TENANT_ID);
            item1.setItemDTO(itemDTO1);


            Item save1 = sinergiaSDKService.createItem(item1, Map.of());
            assertThat(save1).isNotNull();
            assertThat(save1.getId()).isNotNull();

            Item item2 = new Item();
            item2.setContainerId(CONTAINER_ID);
            item2.setTenantId(TENANT_ID);
            item2.setProcessId(PROCESS_ID);
            ItemDTO itemDTO2 = new ItemDTO();
            itemDTO2.setType("String");
            itemDTO2.setActions(actions);
            itemDTO2.setRequiredAsset(reqiredAsset);
            LinkedHashMap<String, Object> data2 = new LinkedHashMap<>();
            data2.put(PROPERTY_ENTITY_NAME, ENTITY_NAME);
            LinkedHashMap<String, Object> resources2 = new LinkedHashMap<>();
            LinkedHashMap<String, Object> fileResources2 = (LinkedHashMap<String, Object>) response2.get(RESOURCES);
            LinkedHashMap<String, Object> upload2 = (LinkedHashMap<String, Object>) response2.get(UPLOAD);
            resources2.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, fileResources2.get(PROPERTY_FILE_SIZE_USER_FRIENDLY));
            resources2.put(PROPERTY_ORIGINAL_FILE_NAME, fileModel2.getFileName());
            resources2.put(PROPERTY_FILE_EXTENSION, fileResources2.get(PROPERTY_FILE_EXTENSION));
            resources2.put(MIME_TYPE, upload2.get(MIME_TYPE));
            resources2.put(PROPERTY_FILE_SIZE, fileResources2.get(PROPERTY_FILE_SIZE));
            resources2.put(PROPERTY_ENCODING, upload2.get(CONTENT_TYPE));
            resources2.put(PROPERTY_RESOURCES_ID, upload2.get(ID));
            resources2.put(PROPERTY_DESCRIPTION, null);
            resources2.put(PROPERTY_EXTERNAL_LINK, null);
            data.put(RESOURCES, resources2);
            itemDTO2.setData(data);
            itemDTO2.setPermissions(permissions);
            item2.setCurrentUserInfo(Map.of(PREFERRED_USERNAME, "testUser", CURRENT_PROFILE, new ObjectId().toHexString()));
            item2.setTenantId(TENANT_ID);
            item2.setItemDTO(itemDTO2);

            Item save2 = sinergiaSDKService.createItem(item2, Map.of());
            assertThat(save2).isNotNull();
            assertThat(save2.getId()).isNotNull();

            Item item3 = new Item();
            item3.setContainerId(CONTAINER_ID);
            item3.setTenantId(TENANT_ID);
            item3.setProcessId(PROCESS_ID);
            ItemDTO itemDTO3 = new ItemDTO();
            itemDTO3.setType("String");
            itemDTO3.setActions(actions);
            itemDTO3.setRequiredAsset(reqiredAsset);
            LinkedHashMap<String, Object> data3 = new LinkedHashMap<>();
            data3.put(PROPERTY_ENTITY_NAME, ENTITY_NAME);
            LinkedHashMap<String, Object> resources3 = new LinkedHashMap<>();
            LinkedHashMap<String, Object> fileResources3 = (LinkedHashMap<String, Object>) response3.get(RESOURCES);
            LinkedHashMap<String, Object> upload3 = (LinkedHashMap<String, Object>) response3.get(UPLOAD);
            resources3.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, fileResources3.get(PROPERTY_FILE_SIZE_USER_FRIENDLY));
            resources3.put(PROPERTY_ORIGINAL_FILE_NAME, fileModel3.getFileName());
            resources3.put(PROPERTY_FILE_EXTENSION, fileResources3.get(PROPERTY_FILE_EXTENSION));
            resources3.put(MIME_TYPE, upload3.get(MIME_TYPE));
            resources3.put(PROPERTY_FILE_SIZE, fileResources3.get(PROPERTY_FILE_SIZE));
            resources3.put(PROPERTY_ENCODING, upload3.get(CONTENT_TYPE));
            resources3.put(PROPERTY_RESOURCES_ID, upload3.get(ID));
            resources3.put(PROPERTY_DESCRIPTION, null);
            resources3.put(PROPERTY_EXTERNAL_LINK, null);
            data.put(RESOURCES, resources3);
            itemDTO3.setData(data);
            itemDTO3.setPermissions(permissions);
            item3.setCurrentUserInfo(Map.of(PREFERRED_USERNAME, "testUser", CURRENT_PROFILE, new ObjectId().toHexString()));
            item3.setTenantId(TENANT_ID);
            item3.setItemDTO(itemDTO3);

            Item save3 = sinergiaSDKService.createItem(item3, Map.of());
            assertThat(save3).isNotNull();
            assertThat(save3.getId()).isNotNull();

            fileModel1.setItemId(save1.getId().toString());
            fileModel2.setItemId(save2.getId().toString());
            fileModel3.setItemId(save3.getId().toString());
            mongoDbFileManagementAdapter.replaceMetadataFieldValue((ObjectId) upload1.get(ID),"itemId",save1.getId().toString(),TENANT_ID);
            mongoDbFileManagementAdapter.replaceMetadataFieldValue((ObjectId) upload2.get(ID),"itemId",save2.getId().toString(),TENANT_ID);
            mongoDbFileManagementAdapter.replaceMetadataFieldValue((ObjectId) upload3.get(ID),"itemId",save3.getId().toString(),TENANT_ID);

            String entityIds = save1.getId().toString() + "," + save2.getId().toString() + "," + save3.getId().toString();
            FileDTO respDownload = fileService.downloadMultiFile(entityIds, TENANT_ID);
            assertThat(respDownload).isNotNull();
            assertThat(respDownload.getName()).isEqualTo(entityIds+"file.zip");
            assertThat(respDownload.getExtension()).isEqualTo("zip");
            assertThat(respDownload.getFileContent()).isNotNull();


        }
        catch (Exception e) {
            log.info(e.getMessage(),e);
            assertThat(false).isTrue();

        }


    }




    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }
    private int getRandomInt(){
        String r = ""+ getRandomIntChar() + getRandomIntChar() + getRandomIntChar() + getRandomIntChar() + getRandomIntChar() + getRandomIntChar() + getRandomIntChar() + getRandomIntChar();
        return Integer.valueOf(r).intValue();
    }

    private char getRandomIntChar() {
        Random random = new Random();
        String setOfCharacters = "1234567890";
        int randomInt = random.nextInt(setOfCharacters.length());
        return setOfCharacters.charAt(randomInt);

    }

    private String getRandomString(){
        return "T" + getRandomStringChar() + getRandomStringChar() + getRandomStringChar() + getRandomStringChar() + getRandomStringChar() + getRandomStringChar() + getRandomStringChar() + getRandomStringChar();
    }

    private char getRandomStringChar() {
        Random random = new Random();
        String setOfCharacters = "qwertyuiopasdfghjklzxcvbnm1234567890";
        int randomInt = random.nextInt(setOfCharacters.length());
        return setOfCharacters.charAt(randomInt);

    }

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
