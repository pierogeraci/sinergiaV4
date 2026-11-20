package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.mapper.SinergiaEntityMapper;
import it.csa.sinergia.engine.application.mapper.SinergiaPropertyMapper;
import it.csa.sinergia.engine.domain.exception.WorkflowInUseException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.service.SinergiaEntitySyncService;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityDTO;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EntityWorkflowIntegrityControllerTest {
    @Test
    void aggregate_save_preserves_workflows_and_accepts_default_change_but_rejects_removal() {
        var service = mock(SinergiaEntityUseCase.class);
        var mapper = mock(SinergiaEntityMapper.class);
        var security = mock(SecurityUtils.class);
        when(security.getRealmNameFromToken()).thenReturn("tenant");
        when(security.getCurrentUserInfo()).thenReturn(Map.of("preferred_username", "admin"));
        var controller = new SinergiaEntityController(service,
                mock(it.csa.sinergia.engine.application.inputport.EntityInstancesUseCase.class), mapper, mock(SinergiaPropertyMapper.class),
                security, mock(SinergiaEntitySyncService.class));
        ObjectId entityId = new ObjectId();
        SinergiaWorkflow first = new SinergiaWorkflow();
        first.setId(new ObjectId());
        SinergiaWorkflow second = new SinergiaWorkflow();
        second.setId(new ObjectId());
        SinergiaEntity persisted = new SinergiaEntity();
        persisted.setWorkflows(new ArrayList<>(List.of(first, second)));
        persisted.setDefaultWorkflowId(first.getId());
        when(service.findById(entityId, "tenant")).thenReturn(persisted);
        SinergiaEntity requested = new SinergiaEntity();
        requested.setId(new ObjectId()); // L'identità del percorso, non del payload, governa la scrittura.
        requested.setWorkflows(new ArrayList<>(List.of(first, second)));
        requested.setDefaultWorkflowId(second.getId());
        SinergiaEntityDTO dto = new SinergiaEntityDTO();
        when(mapper.inputRequestObj2DomainObj(dto)).thenReturn(requested);
        when(service.update(requested, "tenant", "admin")).thenReturn(requested);
        controller.updateSinergiaEntity(entityId, dto);
        assertThat(requested.getId()).isEqualTo(entityId);
        assertThat(requested.getWorkflows()).isSameAs(persisted.getWorkflows());
        assertThat(requested.getDefaultWorkflowId()).isEqualTo(second.getId());
        clearInvocations(service);
        requested.setWorkflows(new ArrayList<>(List.of(second)));
        assertThatThrownBy(() -> controller.updateSinergiaEntity(entityId, dto))
                .isInstanceOf(WorkflowInUseException.class);
        verify(service, never()).update(any(), anyString(), anyString());
    }
}
