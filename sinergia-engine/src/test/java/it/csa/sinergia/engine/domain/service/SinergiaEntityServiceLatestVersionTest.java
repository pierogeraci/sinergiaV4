package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SinergiaEntityServiceLatestVersionTest {

    private static final String TENANT_ID = "tenant";
    private static final String ENTITY_NAME = "Documento";

    @Mock
    private MongoDbOutputPort<SinergiaEntityDocument> mongoDbOutputPort;
    @Mock
    private SinergiaEntityDocumentMapper sinergiaEntityDocumentMapper;

    private SinergiaEntityService sinergiaEntityService;

    @BeforeEach
    void setUp() {
        sinergiaEntityService = new SinergiaEntityService(
                null,
                mongoDbOutputPort,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null);
        ReflectionTestUtils.setField(
                sinergiaEntityService,
                "sinergiaEntityDocumentMapper",
                sinergiaEntityDocumentMapper);
    }

    @Test
    void sameVersionDuplicatesPreferDocumentMarkedAsLatest() {
        SinergiaEntityDocument staleDocument = publishedDocument(
                new ObjectId("ffffffffffffffffffffffff"),
                1,
                false,
                new Date(2_000));
        SinergiaEntityDocument currentDocument = publishedDocument(
                new ObjectId("000000000000000000000001"),
                1,
                true,
                new Date(1_000));
        SinergiaEntity expectedEntity = new SinergiaEntity();
        expectedEntity.setId(currentDocument.getId());
        expectedEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);

        when(mongoDbOutputPort.findDocumentListByFieldEqualsTo(
                "entityName",
                ENTITY_NAME,
                TENANT_ID,
                "SinergiaEntityModel",
                SinergiaEntityDocument.class))
                .thenReturn(List.of(staleDocument, currentDocument));
        when(sinergiaEntityDocumentMapper.outputObj2DomainObj(currentDocument))
                .thenReturn(expectedEntity);

        SinergiaEntity result = sinergiaEntityService.findByNameLastVersion(ENTITY_NAME, TENANT_ID);

        assertThat(result).isSameAs(expectedEntity);
        assertThat(result.getId()).isEqualTo(currentDocument.getId());
    }

    @Test
    void higherVersionWinsOverStaleLatestMarker() {
        SinergiaEntityDocument staleLatestDocument = publishedDocument(
                new ObjectId("ffffffffffffffffffffffff"),
                1,
                true,
                new Date(2_000));
        SinergiaEntityDocument higherVersionDocument = publishedDocument(
                new ObjectId("000000000000000000000001"),
                2,
                false,
                new Date(1_000));
        SinergiaEntity expectedEntity = new SinergiaEntity();
        expectedEntity.setId(higherVersionDocument.getId());
        expectedEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);

        when(mongoDbOutputPort.findDocumentListByFieldEqualsTo(
                "entityName",
                ENTITY_NAME,
                TENANT_ID,
                "SinergiaEntityModel",
                SinergiaEntityDocument.class))
                .thenReturn(List.of(staleLatestDocument, higherVersionDocument));
        when(sinergiaEntityDocumentMapper.outputObj2DomainObj(higherVersionDocument))
                .thenReturn(expectedEntity);

        SinergiaEntity result = sinergiaEntityService.findByNameLastVersion(ENTITY_NAME, TENANT_ID);

        assertThat(result).isSameAs(expectedEntity);
        assertThat(result.getId()).isEqualTo(higherVersionDocument.getId());
    }

    private SinergiaEntityDocument publishedDocument(
            ObjectId id,
            int version,
            boolean latestVersion,
            Date modificationDate) {
        SinergiaEntityDocument document = new SinergiaEntityDocument();
        document.setId(id);
        document.setEntityName(ENTITY_NAME);
        document.setTenantId(TENANT_ID);
        document.setVersion(version);
        document.setLatestVersion(latestVersion);
        document.setModificationDate(modificationDate);
        document.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        return document;
    }
}