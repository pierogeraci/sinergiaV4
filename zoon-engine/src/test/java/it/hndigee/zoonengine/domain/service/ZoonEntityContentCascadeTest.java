package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.Reference;
import it.hndigee.zoonengine.domain.model.ZoonContent;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.infrastructure.mapper.ZoonEntityDocumentMapper;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonEntityDocument;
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

class ZoonEntityContentCascadeTest {

    @Test
    void updatesContainerBeforeNewReferencedVersionIsPersisted() {
        ObjectId oldId = new ObjectId();
        ObjectId newId = new ObjectId();
        ObjectId containerId = new ObjectId();
        ZoonEntity referenced = new ZoonEntity();
        referenced.setId(oldId);
        referenced.setEntityName("Fascicolo");
        referenced.setLabelSingle(new Multilingual("Fascicolo", "File"));

        ZoonContent content = new ZoonContent();
        content.setContent(new Reference(oldId, null, null, null, true));
        ZoonEntity container = new ZoonEntity();
        container.setEntityName("Archivio");
        container.setContents(new ArrayList<>(List.of(content)));

        @SuppressWarnings("unchecked")
        MongoDbOutputPort<ZoonEntityDocument> port = mock(MongoDbOutputPort.class);
        ZoonEntityDocument document = new ZoonEntityDocument();
        ZoonEntityDocumentMapper mapper = mock(ZoonEntityDocumentMapper.class);
        when(port.findById(eq(containerId), eq("master"), any(), eq(ZoonEntityDocument.class)))
                .thenReturn(Optional.of(document));
        when(mapper.outputObj2DomainObj(document)).thenReturn(container);

        ZoonEntityService service = spy(new ZoonEntityService(
                null, port, null, null, null, null, null, null, null, null, null, null, null));
        ReflectionTestUtils.setField(service, "zoonEntityDocumentMapper", mapper);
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