package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaWorkflowUseCase;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaNodeDocument;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UtilityWorkflowImageTest {
    private final ItemUseCase items = mock(ItemUseCase.class);
    private final SinergiaWorkflowUseCase workflows = mock(SinergiaWorkflowUseCase.class);
    private final UtilityService service = new UtilityService(workflows, items, null, null, null, null);

    private ItemDocument item() {
        ItemDocument item = new ItemDocument();
        item.setContainerId("container");
        item.setData(new LinkedHashMap<>(Map.of("workflow", List.of())));
        when(items.getItemDocument("item", "master", "protocolInstances")).thenReturn(item);
        return item;
    }

    @Test
    void currentTaskIdentifiesTheInstanceEvenWhenLegacyWorkflowIsEmpty() {
        ItemDocument item = item();
        TaskSummaryDocument task = new TaskSummaryDocument();
        task.setProcessInstanceId(69L);
        task.setStatus("Reserved");
        SinergiaNodeDocument currentNode = new SinergiaNodeDocument();
        currentNode.setUniqueId("node-current");
        task.setZoonWorkflowNode(currentNode);
        item.setTaskSummary(task);
        when(workflows.getProcessImage("master", "container", null, 69L, "node-current", "Reserved"))
                .thenReturn("encoded-svg");
        assertArrayEquals("encoded-svg".getBytes(StandardCharsets.UTF_8),
                service.getWorkflowImage("item", "master", "protocolInstances"));
    }

    @Test
    void historicalWorkflowWithoutTaskSummaryStillWorks() {
        item().setData(new LinkedHashMap<>(Map.of("workflow", List.of(Map.of("instanceId", "12")))));
        when(workflows.getProcessImage("master", "container", null, 12L, null, null)).thenReturn("image");
        assertArrayEquals("image".getBytes(StandardCharsets.UTF_8),
                service.getWorkflowImage("item", "master", "protocolInstances"));
    }

    @Test
    void absentWorkflowReturnsNotFoundInsteadOfIndexOutOfBounds() {
        item();
        assertThrows(ResourceNotFoundBusinessException.class,
                () -> service.getWorkflowImage("item", "master", "protocolInstances"));
        verifyNoInteractions(workflows);
    }
}
