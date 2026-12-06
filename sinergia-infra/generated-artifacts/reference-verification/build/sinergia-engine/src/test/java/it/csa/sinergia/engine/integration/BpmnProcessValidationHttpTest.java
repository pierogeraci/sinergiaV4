package it.csa.sinergia.engine.integration;

import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Status;
import it.csa.sinergia.engine.domain.service.BpmnProcessService;
import it.csa.sinergia.engine.application.outputport.BpmnProcessRepository;
import it.csa.sinergia.engine.infrastructure.exception.CommonExceptionHandler;
import it.csa.sinergia.engine.infrastructure.rest.controller.admin.BpmnProcessController;
import it.csa.sinergia.engine.domain.exception.AccessDeniedBusinessException;
import it.csa.sinergia.engine.infrastructure.security.AdminAccessGuard;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.ArrayList;
import java.util.Date;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Verifica HTTP del contratto di validazione senza richiedere un mongod locale. */
class BpmnProcessValidationHttpTest {

    private static final String BPMN = "<bpmn2:definitions xmlns:bpmn2='http://www.omg.org/spec/BPMN/20100524/MODEL'>"
            + "<bpmn2:process id='p'><bpmn2:subProcess id='nested'>"
            + "<bpmn2:receiveTask id='unsupported-receive'/></bpmn2:subProcess></bpmn2:process>"
            + "</bpmn2:definitions>";

    private final AtomicReference<BpmnProcessVersion> storedDraft = new AtomicReference<>();
    private BpmnProcessRepository repository;
    private AdminAccessGuard adminGuard;
    private MockMvc http;

    @BeforeEach
    void setup() {
        repository = mock(BpmnProcessRepository.class);
        when(repository.createDraft(anyString(), anyString(), anyString(), anyString(), anyList(), anyString()))
                .thenAnswer(invocation -> {
                    BpmnProcessVersion draft = new BpmnProcessVersion();
                    draft.setId("draft-id");
                    draft.setProcessKey(invocation.getArgument(1));
                    draft.setName(invocation.getArgument(2));
                    draft.setBpmn(invocation.getArgument(3));
                    draft.setValidationIssues(new ArrayList<>(invocation.getArgument(4)));
                    draft.setStatus(Status.DRAFT);
                    draft.setRevision(1);
                    draft.setCreationDate(new Date());
                    storedDraft.set(draft);
                    return draft;
                });
        when(repository.findById(anyString(), eq("draft-id")))
                .thenAnswer(invocation -> Optional.ofNullable(storedDraft.get()));

        SecurityUtils security = mock(SecurityUtils.class);
        when(security.getRealmNameFromToken()).thenReturn("tenant-a");
        when(security.getUsernameFromToken()).thenReturn("admin");
        adminGuard = mock(AdminAccessGuard.class);
        http = MockMvcBuilders.standaloneSetup(
                        new BpmnProcessController(new BpmnProcessService(repository),
                                mock(it.csa.sinergia.engine.application.inputport.BpmnPublicationUseCase.class),
                                mock(it.csa.sinergia.engine.application.inputport.BpmnUnpublicationUseCase.class), security,
                                adminGuard))
                .setControllerAdvice(new CommonExceptionHandler())
                .build();
    }

    @Test
    void createAndReadReturnPersistedUnsupportedElementIssues() throws Exception {
        String request = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(
                java.util.Map.of("processKey", "nested-process", "name", "Nested process", "bpmn", BPMN));

        http.perform(post("/api/bpmn-process").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.validationIssues[0].code").value("UNSUPPORTED_ELEMENT"))
                .andExpect(jsonPath("$.validationIssues[0].elementId").value("unsupported-receive"))
                .andExpect(jsonPath("$.validationIssues[0].params.type").value("receiveTask"))
                .andExpect(jsonPath("$.bpmn").value(org.hamcrest.Matchers.containsString("unsupported-receive")));

        http.perform(get("/api/bpmn-process/draft-id"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.validationIssues[0].elementId").value("unsupported-receive"))
                .andExpect(jsonPath("$.validationIssues[0].params.type").value("receiveTask"))
                .andExpect(jsonPath("$.bpmn").value(org.hamcrest.Matchers.containsString("unsupported-receive")));
    }

    @Test
    void validateReportsUnsupportedNodesWithoutCreatingDraft() throws Exception {
        String request = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(
                java.util.Map.of("bpmn", BPMN));

        http.perform(post("/api/bpmn-process/validate").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("UNSUPPORTED_ELEMENT"))
                .andExpect(jsonPath("$[0].elementId").value("unsupported-receive"))
                .andExpect(jsonPath("$[0].params.type").value("receiveTask"));

        org.mockito.Mockito.verifyNoInteractions(repository);
    }

    @Test
    void validateRequiresAdmin() throws Exception {
        doThrow(new AccessDeniedBusinessException("no", "FORBIDDEN")).when(adminGuard).requireAdmin();

        http.perform(post("/api/bpmn-process/validate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bpmn\":\"" + BPMN.replace("\"", "\\\"") + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(content().string("FORBIDDEN"));
    }
}
