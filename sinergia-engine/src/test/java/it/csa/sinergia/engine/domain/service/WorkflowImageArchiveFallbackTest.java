package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.outputport.BpmnProcessRepository;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.application.outputport.WorkflowEngineOutputPort;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Status;
import it.csa.sinergia.engine.domain.service.bpmn.BpmnDiagramSvgRenderer;
import it.csa.sinergia.engine.infrastructure.mapper.NodeDefinitionMapper;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaNodeToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.mapper.TaskSummaryMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import org.junit.jupiter.api.Test;
import org.kie.server.api.model.instance.NodeInstance;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_FAILED_RETRIVE_PROCESSED_IMAGE_ERROR_CODE;

class WorkflowImageArchiveFallbackTest {
    private static final String SVG = """
            <svg xmlns="http://www.w3.org/2000/svg" width="200" height="80">
              <g id="task-approval" bpmn2nodeid="task-approval">
                <rect x="10" y="10" width="120" height="40" fill="white" stroke="black"/>
                <text x="20" y="35">Approval</text>
              </g>
            </svg>
            """;
    private static final String BPMN_WITH_DI = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL"
              xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
              xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
              xmlns:di="http://www.omg.org/spec/DD/20100524/DI" id="definitions">
              <bpmn:process id="protocol" isExecutable="true">
                <bpmn:startEvent id="start"/>
                <bpmn:userTask id="task-approval" name="Approval &amp; review"/>
                <bpmn:sequenceFlow id="flow" sourceRef="start" targetRef="task-approval"/>
              </bpmn:process>
              <bpmndi:BPMNDiagram id="diagram">
                <bpmndi:BPMNPlane id="plane" bpmnElement="protocol">
                  <bpmndi:BPMNShape id="start-di" bpmnElement="start">
                    <dc:Bounds x="20" y="30" width="36" height="36"/>
                  </bpmndi:BPMNShape>
                  <bpmndi:BPMNShape id="task-di" bpmnElement="task-approval">
                    <dc:Bounds x="110" y="20" width="130" height="70"/>
                  </bpmndi:BPMNShape>
                  <bpmndi:BPMNEdge id="flow-di" bpmnElement="flow">
                    <di:waypoint x="56" y="48"/>
                    <di:waypoint x="110" y="48"/>
                  </bpmndi:BPMNEdge>
                </bpmndi:BPMNPlane>
              </bpmndi:BPMNDiagram>
            </bpmn:definitions>
            """;

    private final WorkflowEngineOutputPort kie = mock(WorkflowEngineOutputPort.class);
    private final BpmnProcessRepository archive = mock(BpmnProcessRepository.class);
    private final SinergiaWorkflowService service = new SinergiaWorkflowService(
            kie, mock(MongoDbOutputPort.class), mock(MongoDbOutputPort.class),
            mock(NodeDefinitionMapper.class), mock(TaskSummaryMapper.class),
            mock(SinergiaNodeToDocumentMapper.class), archive);

    @Test
    void missingKieImageUsesOnlyExactPublishedVersionAndMarksItsLiveNode() {
        BpmnProcessVersion published = new BpmnProcessVersion();
        published.setProcessKey("protocol");
        published.setContainerId("master.sinergia.processo_1.0.11");
        published.setStatus(Status.PUBLISHED);
        published.setSvg(SVG);
        when(kie.getProcessInstancesImage(published.getContainerId(), 41L, "master")).thenReturn(Optional.empty());
        NodeInstance currentNode = mock(NodeInstance.class);
        when(currentNode.getNodeId()).thenReturn("task-approval");
        when(kie.findActiveNodeInstances(41L, "master")).thenReturn(List.of(currentNode));
        when(archive.findByContainerId("master", published.getContainerId())).thenReturn(List.of(published));

        String result = service.getProcessImage(
                "master", published.getContainerId(), "protocol", 41L, "task-approval", "Reserved");
        String rendered = new String(Base64.getDecoder().decode(result), StandardCharsets.UTF_8);

        assertTrue(rendered.contains("data-sinergia-state=\"active\""));
        assertTrue(rendered.contains("sinergia-current-node"));
        assertTrue(rendered.contains("task-approval"));
        assertEquals(SVG, published.getSvg(), "l'archivio della versione non viene modificato");
        verify(kie, never()).startProcessInstance(anyString(), anyString(), anyString(), anyMap());
        verify(kie, never()).signalProcessInstance(anyString(), anyLong(), anyString(), any(), anyString());
    }

    @Test
    void missingSvgIsGeneratedFromTheExactArchivedBpmnWithoutRestartingItsContainer() {
        BpmnProcessVersion published = new BpmnProcessVersion();
        published.setProcessKey("protocol");
        published.setContainerId("master.sinergia.processo_1.0.11");
        published.setVersion(11);
        published.setStatus(Status.PUBLISHED);
        published.setBpmn(BPMN_WITH_DI);
        when(kie.getProcessInstancesImage(published.getContainerId(), 69L, "master"))
                .thenThrow(new TechnicalException("KIE image lookup failed",
                        TECHNICAL_ERROR_FAILED_RETRIVE_PROCESSED_IMAGE_ERROR_CODE,
                        new Exception("image unavailable")));
        when(kie.findActiveNodeInstances(69L, "master"))
                .thenThrow(new RuntimeException("Cannot find KieModule: archived package is not loaded"));
        when(archive.findByContainerId("master", published.getContainerId())).thenReturn(List.of(published));

        String result = service.getProcessImage(
                "master", published.getContainerId(), "protocol", 69L, "task-approval", "Reserved");
        String rendered = new String(Base64.getDecoder().decode(result), StandardCharsets.UTF_8);

        assertTrue(rendered.startsWith("<svg"));
        assertTrue(rendered.contains("viewBox=\"0 0 260 110\""));
        assertTrue(rendered.contains("data-element-id=\"task-approval\""));
        assertTrue(rendered.contains("data-sinergia-state=\"active\""));
        assertTrue(rendered.contains("Approval"));
        assertTrue(rendered.contains("&amp;"));
        assertTrue(rendered.contains("review"));
        assertTrue(rendered.contains("marker-end=\"url(#bpmn-arrow)\""));
        assertNull(published.getSvg(), "la versione archiviata resta immutata");
        verify(kie, never()).startProcessInstance(anyString(), anyString(), anyString(), anyMap());
        verify(kie, never()).signalProcessInstance(anyString(), anyLong(), anyString(), any(), anyString());
    }

    @Test
    void archivedBpmnRendererRejectsMissingOrMismatchedDiagramInterchange() {
        BpmnDiagramSvgRenderer renderer = new BpmnDiagramSvgRenderer();
        assertThrows(IllegalArgumentException.class, () -> renderer.render("<definitions/>", "protocol"));
        assertThrows(IllegalArgumentException.class, () -> renderer.render(BPMN_WITH_DI, "other-process"));
    }

    @Test
    void unrelatedKieImageFailureDoesNotSilentlyUseTheArchive() {
        when(kie.getProcessInstancesImage("container", 42L, "master"))
                .thenThrow(new IllegalStateException("connection refused"));

        assertThrows(IllegalStateException.class,
                () -> service.getProcessImage("master", "container", "protocol", 42L, null, null));
        verify(archive, never()).findByContainerId("master", "container");
    }

    @Test
    void missingOrAmbiguousArchiveNeverReturnsAnUnverifiedDiagram() {
        when(kie.getProcessInstancesImage("container", 42L, "master")).thenReturn(Optional.empty());
        BpmnProcessVersion first = new BpmnProcessVersion();
        first.setProcessKey("protocol");
        first.setSvg(SVG);
        BpmnProcessVersion duplicate = new BpmnProcessVersion();
        duplicate.setProcessKey("protocol");
        duplicate.setSvg(SVG);
        when(archive.findByContainerId("master", "container")).thenReturn(List.of(first, duplicate));

        assertThrows(ResourceNotFoundBusinessException.class,
                () -> service.getProcessImage("master", "container", "protocol", 42L, null, null));
        verify(kie, never()).findActiveNodeInstances(anyLong(), anyString());
    }
}
