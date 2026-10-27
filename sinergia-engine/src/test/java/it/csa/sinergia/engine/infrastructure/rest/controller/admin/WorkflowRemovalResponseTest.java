package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import it.csa.sinergia.engine.application.inputport.WorkflowUseCase;
import it.csa.sinergia.engine.application.mapper.SinergiaWorkflowMapper;
import it.csa.sinergia.engine.domain.exception.WorkflowInUseException;
import it.csa.sinergia.engine.infrastructure.exception.CommonExceptionHandler;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Map;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class WorkflowRemovalResponseTest {
    @Test
    void admin_receives_conflict_reason_or_retryable_service_error_not_an_opaque_error_code() throws Exception {
        WorkflowUseCase service = mock(WorkflowUseCase.class);
        SecurityUtils security = mock(SecurityUtils.class);
        when(security.getCurrentUserInfo()).thenReturn(Map.of("preferred_username", "admin"));
        when(security.getRealmNameFromToken()).thenReturn("tenant");
        var mvc = MockMvcBuilders.standaloneSetup(new WorkflowController(service,
                mock(SinergiaWorkflowMapper.class), security))
                .setControllerAdvice(new CommonExceptionHandler()).build();
        ObjectId entity = new ObjectId();
        ObjectId workflow = new ObjectId();
        when(service.deleteById(workflow, entity, "tenant", "admin"))
                .thenThrow(new WorkflowInUseException("Conservare la configurazione: pratiche aperte.", "WORKFLOW_IN_USE"))
                .thenThrow(new WorkflowInUseException("Impossibile verificare: riprovare.", "WORKFLOW_USAGE_UNAVAILABLE"));
        String url = "/api/sinergiaworkflow/" + entity + "/workflow/" + workflow;
        mvc.perform(delete(url)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORKFLOW_IN_USE"))
                .andExpect(jsonPath("$.message").value("Conservare la configurazione: pratiche aperte."));
        mvc.perform(delete(url)).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("WORKFLOW_USAGE_UNAVAILABLE"));
    }
}
