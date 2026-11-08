package it.csa.sinergia.engine.infrastructure.persistence;

import com.mongodb.client.gridfs.model.GridFSFile;
import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.FileModel;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaMapper;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import lombok.extern.slf4j.Slf4j;
import org.assertj.core.api.Assertions;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.stereotype.Component;
import org.springframework.util.ResourceUtils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static it.csa.sinergia.engine.domain.utils.ConstResponse.VERSION;
import static org.assertj.core.api.Assertions.assertThat;

@Component
@Slf4j
class MongoDbFileManagerAdapterTest extends TestContainersManagerLight {

    private static final String DATABASE_NAME = "testdb";

    private static final String user = "userTest";

    private static final String FIELD_NAME = "itemId";

    @Autowired
    MongoDbFileManagementAdapter mongoDbFileManagementAdapter;

    @Autowired
    SearchCriteriaMapper searchCriteria2QueryMapper;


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

    @Test
    void saveFile_KO_fileModelNull() {

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.saveFile(null, DATABASE_NAME))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void saveFile_KO_ContentNull() {

        File file = getTextFileFromResource();
        ObjectId id = null;
        String contentType = null;
        try {
            contentType = Files.probeContentType(Path.of(file.getPath()));
        } catch (IOException e) {
            assertThat(false).isTrue();
        }
        if (contentType == null) {
            contentType = "application/octet-stream"; // default se non rilevato
        }

        FileModel fileModel = new FileModel();
        fileModel.setContent(null);
        fileModel.setFileName(file.getName());
        fileModel.setFileType("txt");
        fileModel.setDescription("text file");
        fileModel.setContentType(contentType);
        fileModel.setItemId("item1");

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void saveFile_KO_filenameNull() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            String contentType = null;
            try {
                contentType = Files.probeContentType(Path.of(file.getPath()));
            } catch (IOException e) {
                assertThat(false).isTrue();
            }
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(null);
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId("item1");

            Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME))
                    .isInstanceOf(IllegalArgumentException.class);
        } catch (FileNotFoundException e) {
            assertThat(false).isTrue();
        }
    }

    @Test
    void saveFile_KO_filetypeNull() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            String contentType = null;
            try {
                contentType = Files.probeContentType(Path.of(file.getPath()));
            } catch (IOException e) {
                assertThat(false).isTrue();
            }
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType(null);
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId("item1");

            Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME))
                    .isInstanceOf(IllegalArgumentException.class);

        } catch (FileNotFoundException e) {
            assertThat(false).isTrue();
        }
    }

    @Test
    void saveFile_KO_databaseNull() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            String contentType = null;
            try {
                contentType = Files.probeContentType(Path.of(file.getPath()));
            } catch (IOException e) {
                assertThat(false).isTrue();
            }
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType(null);
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId("item1");

            Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.saveFile(fileModel, null))
                    .isInstanceOf(IllegalArgumentException.class);

        } catch (FileNotFoundException e) {
            assertThat(false).isTrue();
        }
    }

    @Test
    void saveFile_Ok() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            String contentType = Files.probeContentType(Path.of(file.getPath()));
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId("item1");

            id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);

            assertThat(id).isNotNull();
        }
        catch (Exception e) {
            assertThat(false).isTrue();
    }

    }

    @Test
    void getFileById_Ok() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            String itemName = "itemTest";
            String contentType = Files.probeContentType(Path.of(file.getPath()));
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId(itemName);

            id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);

            Optional<GridFsResource> result = mongoDbFileManagementAdapter.getFileById(id, DATABASE_NAME);

            assertThat(result).isPresent();
            assertThat(result.get().getGridFSFile().getObjectId()).isEqualTo(id);
            assertThat(result.get().getGridFSFile().getMetadata().get("itemId")).isEqualTo(itemName);
        }
        catch (Exception e) {
            assertThat(false).isTrue();
        }

    }

    @Test
    void getFileById_NotExist() {
        ObjectId id = testId(getRandomInt());
        Optional<GridFsResource> result = mongoDbFileManagementAdapter.getFileById(id, DATABASE_NAME);
        assertThat(result).isNotPresent();
    }

    @Test
    void getFileById_databaseNull() {
        ObjectId id = testId(getRandomInt());

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.getFileById(id, null))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void getFileById_IdNull() {

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.getFileById(null, DATABASE_NAME))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void logicalDeleteFileById_databaseNull() {
        ObjectId id = testId(getRandomInt());

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.logicalDeleteFileById(id, null, user))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void logicalDeleteFileById_IdNull() {

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.logicalDeleteFileById(null, DATABASE_NAME, user))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void logicalDeleteFileById_NotExist() {
        ObjectId id = testId(getRandomInt());
        boolean result = mongoDbFileManagementAdapter.logicalDeleteFileById(id, DATABASE_NAME, user);
        assertThat(result).isFalse();
    }

    @Test
    void logicalDeleteFileById_OK() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            String contentType = Files.probeContentType(Path.of(file.getPath()));
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId("item");

            id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);
            boolean result = mongoDbFileManagementAdapter.logicalDeleteFileById(id, DATABASE_NAME, user);
            assertThat(result).isTrue();
            Optional<GridFsResource> optionalFile = mongoDbFileManagementAdapter.getFileById(id, DATABASE_NAME);
            assertThat(optionalFile).isNotPresent();

        }
        catch (Exception e) {
            assertThat(false).isTrue();
        }

    }

    @Test
    void deleteFileById_databaseNull() {
        ObjectId id = testId(getRandomInt());

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.deleteFileById(id, null))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void deleteFileById_IdNull() {

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.deleteFileById(null, DATABASE_NAME))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void deleteFileById_NotExist() {
        ObjectId id = testId(getRandomInt());
        boolean result = mongoDbFileManagementAdapter.deleteFileById(id, DATABASE_NAME);
        assertThat(result).isFalse();
    }

    @Test
    void deleteFileById_OK() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            String contentType = Files.probeContentType(Path.of(file.getPath()));
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId("item");

            id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);
            boolean result = mongoDbFileManagementAdapter.deleteFileById(id, DATABASE_NAME);
            assertThat(result).isTrue();
            Optional<GridFsResource> optionalFile = mongoDbFileManagementAdapter.getFileById(id, DATABASE_NAME);
            assertThat(optionalFile).isNotPresent();

        }
        catch (Exception e) {
            assertThat(false).isTrue();
        }

    }

    @Test
    void searchFiles_databaseNull() {
        Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE);

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.searchFiles(new Query(), new Query(), pageable, null))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void searchFiles_ok() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            String itemName = getRandomItem();
            String contentType = Files.probeContentType(Path.of(file.getPath()));
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file search");
            fileModel.setContentType(contentType);
            fileModel.setItemId(itemName);

            id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);

            SearchResults result = null;
            SearchFilter filterItemName = new SearchFilter("metadata.itemId", SearchOperationType.EQ, SearchLogicalCondition.AND, itemName);
            SearchCriteria searchCriteria = new SearchCriteria();
            searchCriteria.setFilters(List.of(filterItemName));

            Query query = searchCriteria2QueryMapper.domainObj2OutputObject(searchCriteria);
            Query count = searchCriteria2QueryMapper.domainObj2OutputObject(searchCriteria);
            Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE);
            result = mongoDbFileManagementAdapter.searchFiles(query, count, pageable, DATABASE_NAME);
            assertThat(result).isNotNull();
            List <GridFSFile> list = result.getItems();
            assertThat(list).isNotEmpty();
            assertThat(list.get(0).getObjectId()).isEqualTo(id);
            assertThat(list.get(0).getMetadata().get("itemId")).isEqualTo(itemName);
        } catch (Exception e){
            assertThat(false);
        }

    }

    @Test
    void searchFiles_notFound() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            String itemNameInsert = getRandomItem();
            String itemNameSearch = "ItemSearchTestSearch";
            String contentType = Files.probeContentType(Path.of(file.getPath()));
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId(itemNameInsert);

            id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);

            SearchResults result = null;
            SearchFilter filterItemName = new SearchFilter("metadata.itemName", SearchOperationType.EQ, SearchLogicalCondition.AND, itemNameSearch);
            SearchCriteria searchCriteria = new SearchCriteria();
            searchCriteria.setFilters(List.of(filterItemName));

            Query query = searchCriteria2QueryMapper.domainObj2OutputObject(searchCriteria);
            Query count = searchCriteria2QueryMapper.domainObj2OutputObject(searchCriteria);
            Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE);
            result = mongoDbFileManagementAdapter.searchFiles(query, count, pageable, DATABASE_NAME);
            assertThat(result).isNotNull();
            assertThat(result.getTotalElements()==0);
            List list = result.getItems();
            assertThat(list).isEmpty();
        } catch (Exception e){
            assertThat(false);
        }

    }

    @Test
    void getFiles_databaseNull() {

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.getFiles(new Query(), null))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void getFiles_ok() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            String itemName = getRandomItem();
            String contentType = Files.probeContentType(Path.of(file.getPath()));
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file search");
            fileModel.setContentType(contentType);
            fileModel.setItemId(itemName);

            id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);

            List<GridFsResource> result = null;
            SearchFilter filterItemName = new SearchFilter("metadata.itemName", SearchOperationType.EQ, SearchLogicalCondition.AND, itemName);
            SearchCriteria searchCriteria = new SearchCriteria();
            searchCriteria.setFilters(List.of(filterItemName));

            Query query = searchCriteria2QueryMapper.domainObj2OutputObject(searchCriteria);

            result = mongoDbFileManagementAdapter.getFiles(query, DATABASE_NAME);
            assertThat(result).isNotNull();
            assertThat(result.get(0)).isNotNull();
            assertThat(result.get(0).getGridFSFile().getObjectId()).isEqualTo(id);
            assertThat(result.get(0).getGridFSFile().getMetadata().get("itemId")).isEqualTo(itemName);
        } catch (Exception e){
            assertThat(false);
        }

    }

    @Test
    void getFiles_notFound() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            String itemNameInsert = getRandomItem();
            String itemNameSearch = "ItemGetFileTestSearch";
            String contentType = Files.probeContentType(Path.of(file.getPath()));
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId(itemNameInsert);

            id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);

            List<GridFsResource> result = null;
            SearchFilter filterItemName = new SearchFilter("metadata.itemName", SearchOperationType.EQ, SearchLogicalCondition.AND, itemNameSearch);
            SearchCriteria searchCriteria = new SearchCriteria();
            searchCriteria.setFilters(List.of(filterItemName));

            Query query = searchCriteria2QueryMapper.domainObj2OutputObject(searchCriteria);
            result = mongoDbFileManagementAdapter.getFiles(query,DATABASE_NAME);
            assertThat(result).isEmpty();
        } catch (Exception e){
            assertThat(false);
        }

    }

    @Test
    void updateFile_KO_idNull() {

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.updateFile(null,new FileModel(), DATABASE_NAME))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateFile_KO_fileModelNull() {
        ObjectId id = testId(getRandomInt());

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.updateFile(id,null, DATABASE_NAME))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateFile_KO_ContentNull() {

        ObjectId id = testId(getRandomInt());
        File file = getTextFileFromResource();
        ObjectId upId = null;
        String contentType = null;
        try {
            contentType = Files.probeContentType(Path.of(file.getPath()));
        } catch (IOException e) {
            assertThat(false).isTrue();
        }
        if (contentType == null) {
            contentType = "application/octet-stream"; // default se non rilevato
        }

        FileModel fileModel = new FileModel();
        fileModel.setContent(null);
        fileModel.setFileName(file.getName());
        fileModel.setFileType("txt");
        fileModel.setDescription("text file");
        fileModel.setContentType(contentType);
        fileModel.setItemId("item1");

        assertThat(upId).isNull();
        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.updateFile(id, fileModel, DATABASE_NAME))
                .isInstanceOf(IllegalArgumentException.class);


    }

    @Test
    void updateFile_KO_filenameNull() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = testId(getRandomInt());
            ObjectId upId = null;
            String contentType = null;
            try {
                contentType = Files.probeContentType(Path.of(file.getPath()));
            } catch (IOException e) {
                assertThat(false).isTrue();
            }
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(null);
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId("item1");

            Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.updateFile(id,fileModel, DATABASE_NAME))
                    .isInstanceOf(IllegalArgumentException.class);

        } catch (FileNotFoundException e) {
            assertThat(false).isTrue();
        }
    }

    @Test
    void updateFile_KO_filetypeNull() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = testId(getRandomInt());
            ObjectId upId = null;
            String contentType = null;
            try {
                contentType = Files.probeContentType(Path.of(file.getPath()));
            } catch (IOException e) {
                assertThat(false).isTrue();
            }
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType(null);
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId("item1");

            Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.updateFile(id, fileModel, DATABASE_NAME))
                    .isInstanceOf(IllegalArgumentException.class);

        } catch (FileNotFoundException e) {
            assertThat(false).isTrue();
        }
    }

    @Test
    void updateFile_KO_databaseNull() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = testId(getRandomInt());
            ObjectId upId = null;
            String contentType = null;
            try {
                contentType = Files.probeContentType(Path.of(file.getPath()));
            } catch (IOException e) {
                assertThat(false).isTrue();
            }
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId("item1");

            Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.updateFile(id, fileModel, null))
                    .isInstanceOf(IllegalArgumentException.class);

        } catch (FileNotFoundException e) {
            assertThat(false).isTrue();
        }
    }

    @Test
    void updateFile_KO_idNotExsist() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = testId(getRandomInt());
            ObjectId upId = null;
            String contentType = null;
            try {
                contentType = Files.probeContentType(Path.of(file.getPath()));
            } catch (IOException e) {
                assertThat(false).isTrue();
            }
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId("item1");

            Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.updateFile(id, fileModel, DATABASE_NAME))
                    .isInstanceOf(ResourceNotFoundBusinessException.class);

        } catch (FileNotFoundException e) {
            assertThat(false).isTrue();
        }
    }

    @Test
    void updateFile_KO_alreadyDeleted() {
        try {
            File file = getTextFileFromResource();
            String contentType = null;
            try {
                contentType = Files.probeContentType(Path.of(file.getPath()));
            } catch (IOException e) {
                assertThat(false).isTrue();
            }
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId("item1");

            ObjectId id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);
            mongoDbFileManagementAdapter.logicalDeleteFileById(id, DATABASE_NAME,user);

            Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.updateFile(id, fileModel, DATABASE_NAME))
                    .isInstanceOf(BusinessRuleViolationException.class);

        } catch (FileNotFoundException e) {
            assertThat(false).isTrue();
        }
    }

    @Test
    void updateFile_OK() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            ObjectId upId = null;
            String itemNameInsert = "itemNameInsert";
            String itemNameUpdate = "itemNameUpdate";
            String contentType = null;
            try {
                contentType = Files.probeContentType(Path.of(file.getPath()));
            } catch (IOException e) {
                assertThat(false).isTrue();
            }
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId(itemNameInsert);
            fileModel.setVersionNumber("1.0");

            id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);

            FileModel fileModelUpdate = new FileModel();
            fileModelUpdate.setContent(new FileInputStream(file));
            fileModelUpdate.setFileName(file.getName());
            fileModelUpdate.setFileType("txt");
            fileModelUpdate.setDescription("text file");
            fileModelUpdate.setContentType(contentType);
            fileModelUpdate.setItemId(itemNameUpdate);
            fileModelUpdate.setVersionNumber("2.0");

            upId = mongoDbFileManagementAdapter.updateFile(id, fileModelUpdate, DATABASE_NAME);

            Optional<GridFsResource> updatedFile = mongoDbFileManagementAdapter.getFileById(upId, DATABASE_NAME);

            assertThat(updatedFile).isPresent();
            assertThat(updatedFile.get().getGridFSFile().getMetadata().get("itemId")).isEqualTo(itemNameUpdate);
            assertThat(updatedFile.get().getGridFSFile().getMetadata().get(VERSION)).isEqualTo("2.0");

            Optional<GridFsResource> oldVersionFile = mongoDbFileManagementAdapter.getFileById(id, DATABASE_NAME);
            assertThat(oldVersionFile).isNotPresent();

        }  catch (FileNotFoundException e) {
            assertThat(false).isTrue();
        }
    }

    @Test
    void getMaxVersionFileByItemId_Ok() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            ObjectId id2 = null;
            ObjectId id3 = null;
            ObjectId idMax = null;
            ObjectId idNO = null;
            String itemName = "itemTest";
            String itemID= "itemIDTest";
            String itemIDNo= "itemIDTestNo";
            String contentType = Files.probeContentType(Path.of(file.getPath()));
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId(itemName);
            fileModel.setItemId(itemID);
            fileModel.setVersionNumber("1.5");

            id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);

            FileModel fileModel2 = new FileModel();
            fileModel2.setContent(new FileInputStream(file));
            fileModel2.setFileName(file.getName());
            fileModel2.setFileType("txt");
            fileModel2.setDescription("text file");
            fileModel2.setContentType(contentType);
            fileModel2.setItemId(itemName);
            fileModel2.setItemId(itemID);
            fileModel2.setVersionNumber("3.1");

            idMax = mongoDbFileManagementAdapter.saveFile(fileModel2, DATABASE_NAME);

            FileModel fileModel3 = new FileModel();
            fileModel3.setContent(new FileInputStream(file));
            fileModel3.setFileName(file.getName());
            fileModel3.setFileType("txt");
            fileModel3.setDescription("text file");
            fileModel3.setContentType(contentType);
            fileModel3.setItemId(itemName);
            fileModel3.setItemId(itemID);
            fileModel3.setVersionNumber("2.2");

            id2 = mongoDbFileManagementAdapter.saveFile(fileModel3, DATABASE_NAME);

            FileModel fileModel4 = new FileModel();
            fileModel4.setContent(new FileInputStream(file));
            fileModel4.setFileName(file.getName());
            fileModel4.setFileType("txt");
            fileModel4.setDescription("text file");
            fileModel4.setContentType(contentType);
            fileModel4.setItemId(itemName);
            fileModel4.setItemId(itemID);
            fileModel4.setVersionNumber("3.0");

            id3 = mongoDbFileManagementAdapter.saveFile(fileModel2, DATABASE_NAME);

            FileModel fileModelNO = new FileModel();
            fileModelNO.setContent(new FileInputStream(file));
            fileModelNO.setFileName(file.getName());
            fileModelNO.setFileType("txt");
            fileModelNO.setDescription("text file");
            fileModelNO.setContentType(contentType);
            fileModelNO.setItemId(itemName);
            fileModelNO.setItemId(itemIDNo);
            fileModelNO.setVersionNumber("4.9");

            idNO = mongoDbFileManagementAdapter.saveFile(fileModelNO, DATABASE_NAME);

            Optional<GridFsResource> result = mongoDbFileManagementAdapter.getMaxVersionFileByItemId(itemID, DATABASE_NAME);

            assertThat(result).isPresent();
            assertThat(result.get().getGridFSFile().getObjectId()).isEqualTo(idMax);
            assertThat(result.get().getGridFSFile().getMetadata().get("itemId")).isEqualTo(itemID);
            assertThat(result.get().getGridFSFile().getMetadata().get(VERSION)).isEqualTo("3.1");
        }
        catch (Exception e) {
            assertThat(false).isTrue();
        }

    }

    @Test
    void getMaxVersionFileByItemId_NotExist() {
        String itemId = getRandomItem();
        Optional<GridFsResource> result = mongoDbFileManagementAdapter.getMaxVersionFileByItemId(itemId, DATABASE_NAME);
        assertThat(result).isNotPresent();
    }

    @Test
    void getMaxVersionFileByItemId_databaseNull() {

        Optional<GridFsResource> result = null;
        String itemId = getRandomItem();
        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.getMaxVersionFileByItemId(itemId, null))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void getMaxVersionFileByItemId_itemIdNull() {

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.getMaxVersionFileByItemId(null, DATABASE_NAME))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void replaceFieldValue_KO_id_Null() {

        ObjectId itemId = testId(getRandomInt());

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.replaceMetadataFieldValue(null, FIELD_NAME,itemId.toString(), DATABASE_NAME))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void replaceFieldValue_KO_fieldName_Null() {

        ObjectId id = testId(getRandomInt());
        ObjectId itemId = testId(getRandomInt());

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.replaceMetadataFieldValue(id, null,itemId.toString(), DATABASE_NAME))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void replaceFieldValue_KO_newFieldValue_Null() {

        ObjectId id = testId(getRandomInt());

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.replaceMetadataFieldValue(id, FIELD_NAME,null, DATABASE_NAME))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void replaceFieldValue_KO_database_Null() {

        ObjectId id = testId(getRandomInt());
        ObjectId itemId = testId(getRandomInt());


        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.replaceMetadataFieldValue(id, FIELD_NAME,itemId.toString(), null))
                .isInstanceOf(IllegalArgumentException.class);
    }
    @Test
    void replaceFieldValue_KO_notExisist() {

        ObjectId id = testId(getRandomInt());
        ObjectId itemId = testId(getRandomInt());

        Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.replaceMetadataFieldValue(id, FIELD_NAME,itemId.toString(), DATABASE_NAME))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }
    @Test
    void replaceFieldValue_KO_alreadyDeleted() {
        try {
            File file = getTextFileFromResource();
            ObjectId itemId = testId(getRandomInt());
            String contentType = null;
            try {
                contentType = Files.probeContentType(Path.of(file.getPath()));
            } catch (IOException e) {
                assertThat(false).isTrue();
            }
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId("item1");

            ObjectId id  = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);
            mongoDbFileManagementAdapter.logicalDeleteFileById(id, DATABASE_NAME,user);

            Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.replaceMetadataFieldValue(id, FIELD_NAME,itemId.toString(), DATABASE_NAME))
                    .isInstanceOf(BusinessRuleViolationException.class);

        } catch (FileNotFoundException e) {
            assertThat(false).isTrue();
        }
    }

    @Test
    void replaceFieldValue_OK() {
        try {
            File file = getTextFileFromResource();
            ObjectId id = null;
            ObjectId upId = null;
            ObjectId itemId = testId(getRandomInt());
            String contentType = null;
            try {
                contentType = Files.probeContentType(Path.of(file.getPath()));
            } catch (IOException e) {
                assertThat(false).isTrue();
            }
            if (contentType == null) {
                contentType = "application/octet-stream"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId("item1");

            id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);
            upId = mongoDbFileManagementAdapter.replaceMetadataFieldValue(id, FIELD_NAME,itemId.toString(), DATABASE_NAME);
            assertThat(upId).isNotNull();
            Optional<GridFsResource> upFile = mongoDbFileManagementAdapter.getFileById(upId, DATABASE_NAME);
            assertThat(upFile).isPresent();
            assertThat(upFile.get().getGridFSFile().getMetadata().get(FIELD_NAME)).isEqualTo(itemId.toString());

        } catch (FileNotFoundException e) {
            assertThat(false).isTrue();
        }
    }

    @Test
    void generateAndSaveThumbnail_OK() {
        try {
            File file = getPdfFileFromResource();
            ObjectId id = null;
            String itemNameInsert = "itemNameInsert";
            String contentType = null;
            try {
                contentType = Files.probeContentType(Path.of(file.getPath()));
            } catch (IOException e) {
                assertThat(false).isTrue();
            }
            if (contentType == null) {
                contentType = "application/pdf"; // default se non rilevato
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId(itemNameInsert);
            fileModel.setVersionNumber("1.0");

            id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);
            GridFsResource savedFile = (GridFsResource) mongoDbFileManagementAdapter.getFileById(id, DATABASE_NAME).get();

            mongoDbFileManagementAdapter.generateAndSaveThumbnail(id.toString(), savedFile.getInputStream(),savedFile.getContentType(),savedFile.getFilename(), DATABASE_NAME);
            GridFsResource updatedFile = (GridFsResource) mongoDbFileManagementAdapter.getFileById(id, DATABASE_NAME).get();
            ObjectId thumbnailId = (ObjectId) updatedFile.getGridFSFile().getMetadata().get("thumbnailId");
            assertThat(thumbnailId).isNotNull();
            assertThat(thumbnailId.toString()).isNotBlank();

            String preview = mongoDbFileManagementAdapter.getThumbnailAsBase64(thumbnailId,DATABASE_NAME);

            assertThat(preview).isNotNull();
            assertThat(preview).isNotBlank();

        }  catch (Exception e) {
            log.error(e.getMessage(),e);
            assertThat(false).isTrue();
        }
    }

    @Test
    void generateAndSaveThumbnail_contentTypeNotOK_KO() {
        try {
            File file = getTextFileFromResource();
            String itemNameInsert = "itemNameInsert";
            String contentType = null;
            try {
                contentType = Files.probeContentType(Path.of(file.getPath()));
            } catch (IOException e) {
                assertThat(false).isTrue();
            }

            FileModel fileModel = new FileModel();
            fileModel.setContent(new FileInputStream(file));
            fileModel.setFileName(file.getName());
            fileModel.setFileType("txt");
            fileModel.setDescription("text file");
            fileModel.setContentType(contentType);
            fileModel.setItemId(itemNameInsert);
            fileModel.setVersionNumber("1.0");

            ObjectId id = mongoDbFileManagementAdapter.saveFile(fileModel, DATABASE_NAME);
            GridFsResource savedFile = (GridFsResource) mongoDbFileManagementAdapter.getFileById(id, DATABASE_NAME).get();

            Assertions.assertThatThrownBy(() -> mongoDbFileManagementAdapter.generateAndSaveThumbnail(id.toString(), savedFile.getInputStream(),savedFile.getContentType(),savedFile.getFilename(), DATABASE_NAME))
                    .isInstanceOf(BusinessRuleViolationException.class);

        }catch (Exception e) {
            log.error(e.getMessage(),e);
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

    private String getRandomItem(){
        return "item" + getRandomChar() + getRandomChar() + getRandomChar() + getRandomChar() + getRandomChar() + getRandomChar() + getRandomChar() + getRandomChar();
    }

    private char getRandomChar() {
        Random random = new Random();
        String setOfCharacters = "qwertyuiopasdfghjklzxcvbnm1234567890";
        int randomInt = random.nextInt(setOfCharacters.length());
        return setOfCharacters.charAt(randomInt);

    }


}