package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.VersionDTO;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbFileManagementAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.util.Date;
import java.util.List;

import static it.csa.sinergia.engine.infrastructure.persistence.ConstFileMetadataField.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssetServiceVersionHistoryTest {

    private static final String ITEM_ID = "legacy-item";
    private static final String TENANT_ID = "tenant";

    @Mock
    private MongoDbFileManagementAdapter mongoDbFileManagementAdapter;
    @Mock
    private FileService fileService;
    @Mock
    private MongoDbAdapter<ItemDocument> mongoDbAdapter;
    @Mock
    private SinergiaSDKUseCase sinergiaSDKUseCase;
    @Mock
    private SinergiaEntityUseCase sinergiaEntityUseCase;
    @Mock
    private SearchCriteriaMapper searchCriteriaMapper;
    @Mock
    private ProfileManagementInterface profileManagementInterface;

    private AssetService assetService;

    @BeforeEach
    void setUp() {
        assetService = new AssetService(
                mongoDbFileManagementAdapter,
                fileService,
                mongoDbAdapter,
                sinergiaSDKUseCase,
                sinergiaEntityUseCase,
                searchCriteriaMapper,
                profileManagementInterface);
        ReflectionTestUtils.setField(assetService, "contentTypes", "image/png,application/pdf");

        Query query = new Query();
        when(searchCriteriaMapper.domainObj2OutputObject(any())).thenReturn(query);

        SinergiaProfileModel profile = new SinergiaProfileModel();
        profile.setLabel("Test profile");
        when(profileManagementInterface.getProfileById("profile-1", TENANT_ID)).thenReturn(profile);
    }

    @Test
    void keepsVersionWithoutThumbnailInHistory() throws IOException {
        GridFsResource withoutThumbnail = resource("old.png",
                new Document()
                        .append(VERSION, "1.0")
                        .append(CREATION_PROFILE, "profile-1")
                        .append("modificationDate", new Date()));
        GridFsResource withThumbnail = resource("new.png",
                new Document()
                        .append(VERSION, "1.1")
                        .append(CREATION_PROFILE, "profile-1")
                        .append("thumbnailId", new ObjectId())
                        .append("modificationDate", new Date()));

        when(mongoDbFileManagementAdapter.getFiles(any(Query.class), eq(TENANT_ID)))
                .thenReturn(List.of(withoutThumbnail, withThumbnail));
        lenient().when(mongoDbFileManagementAdapter.getThumbnailAsBase64(isNull(ObjectId.class), eq(TENANT_ID)))
                .thenThrow(new ResourceNotFoundBusinessException("thumbnail missing", "THUMBNAIL_NOT_FOUND"));
        when(mongoDbFileManagementAdapter.getThumbnailAsBase64(any(ObjectId.class), eq(TENANT_ID)))
                .thenReturn("thumbnail");

        List<VersionDTO> versions = assetService.getItemVersions(ITEM_ID, "items", TENANT_ID);

        assertThat(versions).hasSize(2);
        assertThat(versions.get(0).getVersion()).isEqualTo("1.0");
        assertThat(versions.get(0).getPreview()).isNull();
        assertThat(versions.get(1).getPreview()).isEqualTo("thumbnail");
    }

    @Test
    void keepsVersionWhenReferencedThumbnailIsGone() throws IOException {
        ObjectId missingThumbnailId = new ObjectId();
        GridFsResource resource = resource("document.pdf",
                new Document()
                        .append(VERSION, "1.0")
                        .append(CREATION_PROFILE, "profile-1")
                        .append("thumbnailId", missingThumbnailId)
                        .append("modificationDate", new Date()));
        when(mongoDbFileManagementAdapter.getFiles(any(Query.class), eq(TENANT_ID)))
                .thenReturn(List.of(resource));
        when(mongoDbFileManagementAdapter.getThumbnailAsBase64(missingThumbnailId, TENANT_ID))
                .thenThrow(new ResourceNotFoundBusinessException("thumbnail missing", "THUMBNAIL_NOT_FOUND"));

        List<VersionDTO> versions = assetService.getItemVersions(ITEM_ID, "items", TENANT_ID);

        assertThat(versions).singleElement()
                .extracting(VersionDTO::getVersion, VersionDTO::getPreview)
                .containsExactly("1.0", null);
    }

    @Test
    void keepsVersionWhenModificationDateIsAbsent() {
        GridFsResource resource = resource("without-date.png",
                new Document()
                        .append(VERSION, "1.0")
                        .append(CREATION_PROFILE, "profile-1"));
        when(mongoDbFileManagementAdapter.getFiles(any(Query.class), eq(TENANT_ID)))
                .thenReturn(List.of(resource));

        List<VersionDTO> versions = assetService.getItemVersions(ITEM_ID, "items", TENANT_ID);

        assertThat(versions).singleElement()
                .extracting(VersionDTO::getVersion, VersionDTO::getLastModified)
                .containsExactly("1.0", null);
    }

    @Test
    void ignoresThumbnailReadErrorWithoutDroppingVersion() throws IOException {
        ObjectId thumbnailId = new ObjectId();
        GridFsResource resource = resource("unreadable.png",
                new Document()
                        .append(VERSION, "1.0")
                        .append(CREATION_PROFILE, "profile-1")
                        .append("thumbnailId", thumbnailId)
                        .append("modificationDate", new Date()));
        when(mongoDbFileManagementAdapter.getFiles(any(Query.class), eq(TENANT_ID)))
                .thenReturn(List.of(resource));
        when(mongoDbFileManagementAdapter.getThumbnailAsBase64(thumbnailId, TENANT_ID))
                .thenThrow(new IOException("thumbnail stream failed"));

        List<VersionDTO> versions = assetService.getItemVersions(ITEM_ID, "items", TENANT_ID);

        assertThat(versions).hasSize(1);
        assertThat(versions.get(0).getPreview()).isNull();
    }

    private GridFsResource resource(String filename, Document metadata) {
        com.mongodb.client.gridfs.model.GridFSFile gridFsFile =
                mock(com.mongodb.client.gridfs.model.GridFSFile.class);
        when(gridFsFile.getMetadata()).thenReturn(metadata);

        GridFsResource resource = mock(GridFsResource.class);
        when(resource.getGridFSFile()).thenReturn(gridFsFile);
        when(resource.getContentType()).thenReturn(filename.endsWith(".pdf")
                ? "application/pdf"
                : "image/png");
        when(resource.getFilename()).thenReturn(filename);
        return resource;
    }
}