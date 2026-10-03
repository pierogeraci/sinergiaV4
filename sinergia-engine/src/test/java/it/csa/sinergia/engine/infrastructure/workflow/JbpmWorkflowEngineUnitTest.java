package it.csa.sinergia.engine.infrastructure.workflow;

import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.infrastructure.mapper.ProcessDefinitionModelToJbpmProcessDefinition;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JbpmWorkflowEngineUnitTest {

    private final ProcessDefinitionModelToJbpmProcessDefinition processDefinitionMapper =
            mock(ProcessDefinitionModelToJbpmProcessDefinition.class);

    @DynamicPropertySource
    static void registerKieProps(DynamicPropertyRegistry registry) {
        registry.add("sinergia.engine.config.bpmn.kkie-query-page-size", () -> 10);
    }


    @Test
    void getProcessInstance_shouldThrowTechnicalException() {
        KieServicesClientFactory factory = MockKieServiceFactory.withProcessServicesConfig(processServicesMock -> {
            when(processServicesMock.getProcessInstance(anyString(), anyLong()))
                    .thenThrow(new RuntimeException("Connection refused"));
        });

        JbpmWorkflowEngine engine = new JbpmWorkflowEngine(factory, processDefinitionMapper);

        assertThrows(TechnicalException.class, () ->
                engine.getProcessInstanceById("cont", 1L, "tenant-id")
        );
    }

    @Test
    void getReadyTasks_shouldThrowTechnicalException() {
        Long randomId = new Random().nextLong();

        KieServicesClientFactory factory = MockKieServiceFactory.withUserTaskServicesConfig(userServiceMock -> {
            when(userServiceMock.findTasksByStatusByProcessInstanceId(anyLong(), anyList(), anyInt(), anyInt()))
                    .thenThrow(new RuntimeException("Connection refused"));
        });

        JbpmWorkflowEngine engine = new JbpmWorkflowEngine(factory, processDefinitionMapper);
        ReflectionTestUtils.setField(engine, "pageSize", 10);

        assertThrows(TechnicalException.class, () ->
                engine.getReadyTasks(randomId, 1, "tenant-id")
        );
    }
}
