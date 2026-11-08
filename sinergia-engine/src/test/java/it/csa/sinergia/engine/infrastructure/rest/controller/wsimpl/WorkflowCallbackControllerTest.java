package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import it.csa.sinergia.engine.domain.service.ItemWorkflowReconciler;
import it.csa.sinergia.engine.domain.service.WorkflowRuleTaskService;
import it.csa.sinergia.engine.infrastructure.security.WorkflowCallbackToken;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkflowCallbackControllerTest {

    private static final String SHARED_SECRET = "test-shared-secret";

    @Mock
    private ItemWorkflowReconciler reconciler;
    @Mock
    private WorkflowRuleTaskService ruleTaskService;

    private WorkflowCallbackController controller;

    @BeforeEach
    void setUp() {
        controller = new WorkflowCallbackController(reconciler, ruleTaskService);
        ReflectionTestUtils.setField(controller, "callbackToken", SHARED_SECRET);
    }

    @Test
    void acceptsCallbackSignedForPayloadTenant() {
        when(reconciler.reconcileFromEvent("tenant-a", "container", 42L)).thenReturn(true);

        Map<String, Object> result = controller.callback(tokenFor("tenant-a"), callbackBody("tenant-a"));

        assertEquals(Map.of("changed", true), result);
        verify(reconciler).reconcileFromEvent("tenant-a", "container", 42L);
        verifyNoInteractions(ruleTaskService);
    }

    @Test
    void rejectsTenantATokenReplayedWithTenantBBeforeCallingReconciler() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.callback(tokenFor("tenant-a"), callbackBody("tenant-b")));

        assertEquals(401, error.getStatusCode().value());
        verifyNoInteractions(reconciler, ruleTaskService);
    }

    @Test
    void rejectsLegacySharedTokenBeforeCallingReconciler() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.callback(SHARED_SECRET, callbackBody("tenant-a")));

        assertEquals(401, error.getStatusCode().value());
        verifyNoInteractions(reconciler, ruleTaskService);
    }

    @Test
    void acceptsRuleTaskSignedForPayloadTenant() {
        when(ruleTaskService.accept("tenant-a", "container", 42L, 7L)).thenReturn(true);

        Map<String, Object> result = controller.ruleTask(tokenFor("tenant-a"), Map.of(
                "tenantId", "tenant-a", "containerId", "container",
                "processInstanceId", 42, "workItemId", 7));

        assertEquals(Map.of("accepted", true), result);
        verify(ruleTaskService).accept("tenant-a", "container", 42L, 7L);
        verifyNoInteractions(reconciler);
    }

    @Test
    void rejectsRuleTaskTokenReplayedForAnotherTenantBeforeCallingRuleService() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.ruleTask(tokenFor("tenant-a"), Map.of(
                        "tenantId", "tenant-b", "containerId", "container",
                        "processInstanceId", 42, "workItemId", 7)));

        assertEquals(401, error.getStatusCode().value());
        verifyNoInteractions(reconciler, ruleTaskService);
    }

    private String tokenFor(String tenantId) {
        return WorkflowCallbackToken.forTenant(SHARED_SECRET, tenantId);
    }

    private Map<String, Object> callbackBody(String tenantId) {
        return Map.of("tenantId", tenantId, "containerId", "container", "processInstanceId", 42);
    }
}
