package it.csa.sinergia.engine.application.startup;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.EventStoreOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaEntityEvent;
import it.csa.sinergia.engine.domain.event.listener.SinergiaEntityListener;
import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.utils.ConstEvent;
import it.csa.sinergia.engine.infrastructure.rest.adapter.RestTemplateService;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static it.csa.sinergia.engine.domain.utils.ConstEvent.ZOON_ENTITY_UPDATED;

class WeakreferenceSyncPathsTest {
    @Test
    void twoBootstrapsAndAnUpdateEventSendTheSameReferenceDefinition() {
        var entities = mock(SinergiaEntityUseCase.class);
        var rest = mock(RestTemplateService.class);
        var urls = mock(ConstEvent.class);
        var events = mock(EventStoreOutputPort.class);
        when(urls.getUrlEntitySinergiaEntity()).thenReturn("/sync/entity/");
        var targetId = new ObjectId("000000000000000000000002");
        var target = new SinergiaEntity();
        target.setEntityName("progetto");
        when(entities.findByIdNotDeleted(targetId, "fixture")).thenReturn(target);

        var source = new SinergiaEntity();
        source.setId(new ObjectId("000000000000000000000001"));
        source.setEntityName("pa");
        var property = new SinergiaProperty();
        property.setPropertyName("campowe");
        property.setType(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
        property.setMultiple(true);
        property.setMultipleLookup(true);
        property.setEntityReferenceList(new java.util.ArrayList<>(List.of(new Reference(targetId, null, null, null, false))));
        source.setProperties(new java.util.ArrayList<>(List.of(property)));
        when(entities.findById(source.getId(), "fixture")).thenReturn(source);

        var startup = new EntitySyncStartupRunner(entities, rest, urls);
        ReflectionTestUtils.setField(startup, "tenantId", "fixture");
        ReflectionTestUtils.invokeMethod(startup, "syncEntity", source);
        ReflectionTestUtils.invokeMethod(startup, "syncEntity", source);
        var listener = new SinergiaEntityListener(rest, events, urls);
        ReflectionTestUtils.setField(listener, "entityUseCase", entities);
        var event = new RegisterSinergiaEntityEvent(this, source, "urn:fixture:pa",
                ZOON_ENTITY_UPDATED, "fixture", "fixture-user");
        listener.onAsyncApplicationEvent(event);

        var bodies = ArgumentCaptor.forClass(Object.class);
        verify(rest, times(3)).put(eq("/sync/entity/"), anyMap(), bodies.capture(), eq(Object.class));
        assertThat(bodies.getAllValues().get(1)).isEqualTo(bodies.getAllValues().get(0));
        assertThat(bodies.getAllValues().get(2)).isEqualTo(bodies.getAllValues().get(0));
        var properties = (List<Map<String, Object>>) ((Map<?, ?>) bodies.getAllValues().get(0)).get("properties");
        assertThat(properties.get(0)).containsEntry("name", "campowe")
                .containsEntry("multiple", true).containsEntry("multipleLookup", true)
                .containsEntry("entityReferenceList", List.of(Map.of("name", "progetto", "includeDescendants", false)));
        verify(events).updateEventAsProcessed(event.getCloudEvent().getId(), "fixture");

        // An update must use the persisted definition, not the old event snapshot.
        property.setMultiple(false);
        property.setMultipleLookup(false);
        listener.onAsyncApplicationEvent(event);
        verify(rest, times(4)).put(eq("/sync/entity/"), anyMap(), bodies.capture(), eq(Object.class));
        var updated = (List<Map<String, Object>>) ((Map<?, ?>) bodies.getValue()).get("properties");
        assertThat(updated.get(0)).containsEntry("multiple", false).containsEntry("multipleLookup", false);
    }
}
