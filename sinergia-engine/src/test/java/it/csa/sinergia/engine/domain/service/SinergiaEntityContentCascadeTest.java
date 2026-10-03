package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SinergiaEntityContentCascadeTest {

    @Test
    void updatesContainerBeforeNewReferencedVersionIsPersisted() {
        ObjectId oldId = new ObjectId();
        ObjectId newId = new ObjectId();
        ObjectId containerId = new ObjectId();
        SinergiaEntity referenced = new SinergiaEntity();
        referenced.setId(oldId);
        referenced.setEntityName("Fascicolo");
        referenced.setLabelSingle(new Multilingual("Fascicolo", "File"));

        SinergiaContent content = new SinergiaContent();
        content.setContent(new Reference(oldId, null, null, null, true));
        SinergiaEntity container = new SinergiaEntity();
        container.setEntityName("Archivio");
        container.setContents(new ArrayList<>(List.of(content)));

        @SuppressWarnings("unchecked")
        MongoDbOutputPort<SinergiaEntityDocument> port = mock(MongoDbOutputPort.class);
        SinergiaEntityDocument document = new SinergiaEntityDocument();
        SinergiaEntityDocumentMapper mapper = mock(SinergiaEntityDocumentMapper.class);
        when(port.findById(eq(containerId), eq("master"), any(), eq(SinergiaEntityDocument.class)))
                .thenReturn(Optional.of(document));
        when(mapper.outputObj2DomainObj(document)).thenReturn(container);

        SinergiaEntityService service = spy(new SinergiaEntityService(
                null, port, null, null, null, null, null, null, null, null, null, null, null));
        ReflectionTestUtils.setField(service, "sinergiaEntityDocumentMapper", mapper);
        doReturn(container).when(service).update(same(container), eq("master"), eq("admin"));

        // The new entity id does not exist in the repository yet at this point in update().
        ReflectionTestUtils.invokeMethod(service, "updateContainerContentReference",
                containerId, referenced, newId, "master", "admin");

        assertEquals(newId, content.getContent().getId());
        assertEquals("Fascicolo", content.getContent().getName());
        assertEquals("Fascicolo", content.getContent().getLabelIT());
        assertEquals("File", content.getContent().getLabelEN());
        assertEquals(true, content.getContent().getIncludeDescendants());
        verify(service).update(same(container), eq("master"), eq("admin"));
    }
}