package it.hndigee.zoonengine.application.startup;

import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.domain.utils.ConstEvent;
import it.hndigee.zoonengine.infrastructure.rest.adapter.RestTemplateService;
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
        ZoonEntityUseCase entities = mock(ZoonEntityUseCase.class);
        RestTemplateService rest = mock(RestTemplateService.class);
        ConstEvent urls = mock(ConstEvent.class);
        when(urls.getUrlEntityZoonEntity()).thenReturn("/sync/entity/");
        EntitySyncStartupRunner runner = new EntitySyncStartupRunner(entities, rest, urls);
        ReflectionTestUtils.setField(runner, "tenantId", "master");

        ZoonEntity progetto = new ZoonEntity();
        progetto.setEntityName("progetto");
        progetto.setZoonFolder(false);
        ZoonEntity cartella = new ZoonEntity();
        cartella.setEntityName("cartella");
        cartella.setZoonFolder(true);

        ReflectionTestUtils.invokeMethod(runner, "syncEntity", progetto);
        ReflectionTestUtils.invokeMethod(runner, "syncEntity", cartella);

        ArgumentCaptor<Object> payloads = ArgumentCaptor.forClass(Object.class);
        verify(rest, times(2)).put(eq("/sync/entity/"), anyMap(), payloads.capture(), eq(Object.class));
        assertEquals(Boolean.FALSE, ((Map<?, ?>) payloads.getAllValues().get(0)).get("zoonFolder"));
        assertEquals(Boolean.TRUE, ((Map<?, ?>) payloads.getAllValues().get(1)).get("zoonFolder"));
    }
}