package it.csa.sinergia.engine.application.startup;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.utils.ConstEvent;
import it.csa.sinergia.engine.infrastructure.rest.adapter.RestTemplateService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;

class EntitySyncStartupRunnerTest {

    @Test
    void startupSyncSendsTheRealFolderFlag() {
        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        RestTemplateService rest = mock(RestTemplateService.class);
        ConstEvent urls = mock(ConstEvent.class);
        when(urls.getUrlEntitySinergiaEntity()).thenReturn("/sync/entity/");
        EntitySyncStartupRunner runner = new EntitySyncStartupRunner(entities, rest, urls);
        ReflectionTestUtils.setField(runner, "tenantId", "master");

        SinergiaEntity progetto = new SinergiaEntity();
        progetto.setId(new org.bson.types.ObjectId());
        progetto.setEntityName("progetto");
        progetto.setSinergiaFolder(false);
        SinergiaEntity cartella = new SinergiaEntity();
        cartella.setId(new org.bson.types.ObjectId());
        cartella.setEntityName("cartella");
        cartella.setSinergiaFolder(true);

        ReflectionTestUtils.invokeMethod(runner, "syncEntity", progetto);
        ReflectionTestUtils.invokeMethod(runner, "syncEntity", cartella);

        ArgumentCaptor<Object> payloads = ArgumentCaptor.forClass(Object.class);
        verify(rest, times(2)).put(eq("/sync/entity/"), anyMap(), payloads.capture(), eq(Object.class));
        assertEquals(Boolean.FALSE, ((Map<?, ?>) payloads.getAllValues().get(0)).get("sinergiaFolder"));
        assertEquals(Boolean.TRUE, ((Map<?, ?>) payloads.getAllValues().get(1)).get("sinergiaFolder"));
    }
}