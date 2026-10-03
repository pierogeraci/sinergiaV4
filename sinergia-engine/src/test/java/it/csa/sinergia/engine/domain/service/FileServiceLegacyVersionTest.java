package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbFileManagementAdapter;
import it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl.FileDTO;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;

import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.infrastructure.persistence.ConstFileMetadataField.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileServiceLegacyVersionTest {

    private static final String TENANT_ID = "tenant";

    @Mock
    private MongoDbFileManagementAdapter mongoDbFileManagementAdapter;
    @Mock
    private SearchCriteriaMapper searchCriteriaMapper;

    private FileService fileService;

    @BeforeEach
    void setUp() {
        fileService = new FileService(mongoDbFileManagementAdapter, searchCriteriaMapper);
        when(searchCriteriaMapper.domainObj2OutputObject(any())).thenReturn(new Query());
    }

    @Test
    void downloadsRequestedVersionForLegacyEmbeddedAsset() throws Exception {
        String legacyAssetId = new ObjectId().toHexString();
        GridFsResource legacyResource = mock(GridFsResource.class);
        com.mongodb.client.gridfs.model.GridFSFile gridFsFile =
                mock(com.mongodb.client.gridfs.model.GridFSFile.class);
        when(gridFsFile.getMetadata()).thenReturn(new Document()
                .append(VERSION, "1.0")
                .append("fileType", "pdf"));
        when(legacyResource.getGridFSFile()).thenReturn(gridFsFile);
        when(legacyResource.getFilename()).thenReturn("legacy.pdf");
        when(legacyResource.getContentAsByteArray()).thenReturn(new byte[]{1, 2, 3});

        when(mongoDbFileManagementAdapter.getFiles(any(Query.class), eq(TENANT_ID)))
                .thenReturn(List.of());
        when(mongoDbFileManagementAdapter.getFileById(new ObjectId(legacyAssetId), TENANT_ID))
                .thenReturn(Optional.of(legacyResource));

        FileDTO result = fileService.downloadFile(legacyAssetId, "1.0", TENANT_ID);

        assertThat(result.getName()).isEqualTo("legacy.pdf");
        assertThat(result.getExtension()).isEqualTo("pdf");
        assertThat(result.getFileContent()).containsExactly(1, 2, 3);
        verify(mongoDbFileManagementAdapter).getFileById(new ObjectId(legacyAssetId), TENANT_ID);
    }
}