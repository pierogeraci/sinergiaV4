package it.csa.sinergia.engine.domain.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.csa.sinergia.engine.application.mapper.*;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.infrastructure.mapper.*;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityDTO;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;
import org.springframework.data.mongodb.core.convert.NoOpDbRefResolver;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class FoldersColumnConfigTest {
    private static final FoldersColumnConfig DEFAULT = new FoldersColumnConfig(false, true);

    @Test
    void legacyEntitiesAndEmptyRequestsHaveSafeDefaults() {
        assertEquals(DEFAULT, new SinergiaEntity().effectiveFoldersColumnConfig());
        assertEquals(DEFAULT, FoldersColumnConfig.resolve(null, null));
        assertEquals(DEFAULT, FoldersColumnConfig.resolve(new FoldersColumnConfig(null, null), null));
    }

    @Test
    void omissionPreservesStoredConfiguration() {
        var stored = new FoldersColumnConfig(true, false);
        assertEquals(stored, FoldersColumnConfig.resolve(null, stored));
        assertEquals(stored, FoldersColumnConfig.resolve(new FoldersColumnConfig(null, null), stored));
    }

    @Test
    void partialUpdatesAndExplicitFalseAreNotConfusedWithOmission() {
        assertEquals(new FoldersColumnConfig(false, true),
                FoldersColumnConfig.resolve(new FoldersColumnConfig(false, null), new FoldersColumnConfig(true, true)));
        assertEquals(new FoldersColumnConfig(true, false),
                FoldersColumnConfig.resolve(new FoldersColumnConfig(null, false), new FoldersColumnConfig(true, true)));
    }

    @Test
    void invisiblePermanentColumnIsRejected() {
        var ex = assertThrows(BusinessRuleViolationException.class,
                () -> FoldersColumnConfig.resolve(new FoldersColumnConfig(false, false), null));
        assertEquals(FoldersColumnConfig.INVALID_CONFIGURATION, ex.getErrorCode());
        assertThrows(BusinessRuleViolationException.class,
                () -> FoldersColumnConfig.resolve(new FoldersColumnConfig(false, null), new FoldersColumnConfig(true, false)));
    }

    @Test
    void configurationsOfDifferentEntitiesAreIndependent() {
        var first = new SinergiaEntity();
        var second = new SinergiaEntity();
        first.setFoldersColumnConfig(new FoldersColumnConfig(true, false));
        assertEquals(DEFAULT, second.effectiveFoldersColumnConfig());
        assertNull(second.getFoldersColumnConfig());
    }

    @Test
    void jsonPreservesTheDifferenceBetweenFalseAndOmittedFields() throws Exception {
        var json = new ObjectMapper();
        var dto = json.readValue("{\"foldersColumnConfig\":{\"visible\":false}}", SinergiaEntityDTO.class);
        assertEquals(new FoldersColumnConfig(false, null), dto.getFoldersColumnConfig());
        assertNull(json.readValue("{}", SinergiaEntityDTO.class).getFoldersColumnConfig());
        assertEquals(new FoldersColumnConfig(true, false),
                json.readValue(json.writeValueAsString(new FoldersColumnConfig(true, false)), FoldersColumnConfig.class));
    }

    @Test
    void apiAndPersistenceMappersPreserveMetadataWithoutAddingItemProperties() {
        var api = new SinergiaEntityMapper(mock(SinergiaPropertyMapper.class),
                mock(SinergiaStructuredPropertyMapper.class), mock(SinergiaJobMapper.class),
                mock(SinergiaActionMapper.class), mock(SinergiaPermissionMapper.class),
                mock(SinergiaContentMapper.class), mock(SinergiaWorkflowMapper.class),
                mock(SinergiaPolicyMapper.class), mock(SinergiaLayoutMapper.class));
        var storage = new SinergiaEntityDocumentMapper(mock(SinergiaPropertyDocumentMapper.class),
                mock(SinergiaJobDocumentMapper.class), mock(SinergiaActionToDocumentMapper.class),
                mock(SinergiaPermissionToDocumentMapper.class), mock(SinergiaPermissionToDocumentMapper.class),
                mock(SinergiaStructuredPropertyDocumentMapper.class), mock(SinergiaContentToDocumentMapper.class),
                mock(SinergiaWorkflowToDocumentMapper.class), mock(SinergiaPolicyToDocumentMapper.class),
                mock(SinergiaLayoutToDocumentMapper.class));
        var dto = new SinergiaEntityDTO();
        dto.setId(new ObjectId().toHexString());
        dto.setEntityName("pratica");
        dto.setDeliveryStatus(0);
        dto.setTemplateHtml("entity");
        dto.setFoldersColumnConfig(new FoldersColumnConfig(true, false));
        var domain = api.inputRequestObj2DomainObj(dto);
        var document = storage.domainObj2OutputObject(domain);
        var restored = storage.outputObj2DomainObj(document);
        assertEquals(dto.getFoldersColumnConfig(), restored.getFoldersColumnConfig());
        assertEquals(dto.getFoldersColumnConfig(), api.domainObj2InputRequestObj(restored).getFoldersColumnConfig());
        assertTrue(document.getProperties().isEmpty());
        restored.setFoldersColumnConfig(null);
        assertEquals(DEFAULT, api.domainObj2InputRequestObj(restored).getFoldersColumnConfig());
    }

    @Test
    void mongoConverterRoundTripsEmbeddedRecordWithoutADatabase() throws Exception {
        var context = new MongoMappingContext();
        context.setSimpleTypeHolder(MongoCustomConversions.create(adapter -> {}).getSimpleTypeHolder());
        var converter = new MappingMongoConverter(NoOpDbRefResolver.INSTANCE, context);
        converter.afterPropertiesSet();
        var entity = new SinergiaEntityDocument();
        entity.setId(new ObjectId());
        entity.setFoldersColumnConfig(new FoldersColumnConfig(true, false));
        var bson = new Document();
        converter.write(entity, bson);
        var settings = (Document) bson.get("foldersColumnConfig");
        assertEquals(true, settings.get("visible"));
        assertEquals(false, settings.get("hidden"));
        assertEquals(entity.getFoldersColumnConfig(),
                converter.read(SinergiaEntityDocument.class, bson).getFoldersColumnConfig());
        bson.remove("foldersColumnConfig");
        assertNull(converter.read(SinergiaEntityDocument.class, bson).getFoldersColumnConfig());
    }
}
