package it.csa.sinergia.engine.infrastructure.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.csa.sinergia.engine.application.mapper.*;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityDTO;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.convert.NoOpDbRefResolver;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class EntityOpenPropertyMappingTest {
    private final SinergiaEntityMapper apiMapper =
            new SinergiaEntityMapper(mock(SinergiaPropertyMapper.class),
                    mock(SinergiaStructuredPropertyMapper.class), mock(SinergiaJobMapper.class),
                    mock(SinergiaActionMapper.class), mock(SinergiaPermissionMapper.class),
                    mock(SinergiaContentMapper.class), mock(SinergiaWorkflowMapper.class),
                    mock(SinergiaPolicyMapper.class), mock(SinergiaLayoutMapper.class));
    private final SinergiaEntityDocumentMapper documentMapper =
            new SinergiaEntityDocumentMapper(mock(SinergiaPropertyDocumentMapper.class),
                    mock(SinergiaJobDocumentMapper.class), mock(SinergiaActionToDocumentMapper.class),
                    mock(SinergiaPermissionToDocumentMapper.class), mock(SinergiaPermissionToDocumentMapper.class),
                    mock(SinergiaStructuredPropertyDocumentMapper.class), mock(SinergiaContentToDocumentMapper.class),
                    mock(SinergiaWorkflowToDocumentMapper.class), mock(SinergiaPolicyToDocumentMapper.class),
                    mock(SinergiaLayoutToDocumentMapper.class));

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"subject", "registerCode"})
    void choiceSurvivesApiAndDocumentRoundTrip(String choice) throws Exception {
        SinergiaEntityDTO input = new SinergiaEntityDTO();
        input.setId(new ObjectId().toHexString());
        input.setEntityName("document");
        input.setLabelSingleIT("Documento");
        input.setLabelSingleEN("Document");
        input.setLabelMultiIT("Documenti");
        input.setLabelMultiEN("Documents");
        input.setOpenPropertyName(choice);

        SinergiaEntity domain = apiMapper.inputRequestObj2DomainObj(input);
        assertThat(domain.getOpenPropertyName()).isEqualTo(choice);
        SinergiaEntityDocument document = documentMapper.domainObj2OutputObject(domain);
        assertThat(document.getOpenPropertyName()).isEqualTo(choice);
        SinergiaEntity restored = documentMapper.outputObj2DomainObj(document);
        SinergiaEntityDTO output = apiMapper.domainObj2InputRequestObj(restored);
        assertThat(output.getOpenPropertyName()).isEqualTo(choice);

        ObjectMapper json = new ObjectMapper();
        SinergiaEntityDTO decoded = json.readValue(json.writeValueAsString(output), SinergiaEntityDTO.class);
        assertThat(decoded.getOpenPropertyName()).isEqualTo(choice);
    }

    @Test
    void mongoBsonPersistsChoiceAndReadsLegacyDocumentsWithoutIt() {
        MongoMappingContext context = new MongoMappingContext();
        MappingMongoConverter converter = new MappingMongoConverter(NoOpDbRefResolver.INSTANCE, context);
        converter.afterPropertiesSet();
        SinergiaEntityDocument entity = new SinergiaEntityDocument();
        entity.setId(new ObjectId());
        entity.setOpenPropertyName("subject");

        Document bson = new Document();
        converter.write(entity, bson);
        assertThat(bson.getString("openPropertyName")).isEqualTo("subject");
        assertThat(converter.read(SinergiaEntityDocument.class, bson).getOpenPropertyName())
                .isEqualTo("subject");

        bson.remove("openPropertyName");
        assertThat(converter.read(SinergiaEntityDocument.class, bson).getOpenPropertyName()).isNull();
    }
}
