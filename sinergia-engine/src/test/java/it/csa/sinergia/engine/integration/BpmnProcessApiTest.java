package it.csa.sinergia.engine.integration;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import it.csa.sinergia.engine.domain.exception.AccessDeniedBusinessException;
import it.csa.sinergia.engine.application.inputport.BpmnPublicationUseCase;
import it.csa.sinergia.engine.domain.service.BpmnProcessService;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantMongoDatabaseFactory;
import it.csa.sinergia.engine.infrastructure.exception.CommonExceptionHandler;
import it.csa.sinergia.engine.infrastructure.persistence.BpmnProcessMongoAdapter;
import it.csa.sinergia.engine.infrastructure.rest.controller.admin.BpmnProcessController;
import it.csa.sinergia.engine.infrastructure.security.AdminAccessGuard;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.net.ServerSocket;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Contratto HTTP dell'API dei processi BPMN su Mongo reale; l'autorizzazione è simulata dal guard. */
@EnabledIfEnvironmentVariable(named = "LOOKUP_TEST_MONGOD", matches = ".+")
class BpmnProcessApiTest {
    @TempDir Path temp;
    Process database;
    MongoClient client;
    MockMvc http;
    AdminAccessGuard guard;

    @BeforeEach
    void setup() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        database = new ProcessBuilder(System.getenv("LOOKUP_TEST_MONGOD"), "--dbpath", temp.toString(),
                "--bind_ip", "127.0.0.1", "--port", String.valueOf(port), "--quiet")
                .redirectErrorStream(true).redirectOutput(temp.resolve("mongo.log").toFile()).start();
        client = MongoClients.create("mongodb://127.0.0.1:" + port + "/?serverSelectionTimeoutMS=10000");
        client.getDatabase("admin").runCommand(new Document("ping", 1));
        var repo = new BpmnProcessMongoAdapter(new MongoTemplate(new TenantMongoDatabaseFactory(client, "default_db")));
        var security = mock(SecurityUtils.class);
        when(security.getRealmNameFromToken()).thenReturn("tenant_a");
        when(security.getUsernameFromToken()).thenReturn("admin");
        guard = mock(AdminAccessGuard.class);
        http = MockMvcBuilders.standaloneSetup(new BpmnProcessController(new BpmnProcessService(repo), mock(BpmnPublicationUseCase.class),
                mock(it.csa.sinergia.engine.application.inputport.BpmnUnpublicationUseCase.class), security, guard))
                .setControllerAdvice(new CommonExceptionHandler()).build();
    }

    @AfterEach
    void stop() throws InterruptedException {
        if (client != null) client.close();
        if (database != null) {
            database.destroy();
            database.waitFor(20, java.util.concurrent.TimeUnit.SECONDS);
        }
    }

    private static String json(String processKey, String bpmn, Integer revision) {
        return "{" + (processKey == null ? "" : "\"processKey\":\"" + processKey + "\",")
                + "\"name\":\"Approvazione\",\"bpmn\":\"" + bpmn + "\""
                + (revision == null ? "" : ",\"revision\":" + revision) + "}";
    }

    @Test
    void nonAdminIsRejectedOnEveryEndpoint() throws Exception {
        doThrow(new AccessDeniedBusinessException("no", "FORBIDDEN")).when(guard).requireAdmin();
        http.perform(get("/api/bpmn-process")).andExpect(status().isForbidden()).andExpect(content().string("FORBIDDEN"));
        http.perform(get("/api/bpmn-process/by-key/p/versions")).andExpect(status().isForbidden());
        http.perform(get("/api/bpmn-process/abc")).andExpect(status().isForbidden());
        http.perform(get("/api/bpmn-process/abc/status")).andExpect(status().isForbidden());
        http.perform(post("/api/bpmn-process").contentType(MediaType.APPLICATION_JSON).content(json("p", "<x/>", null)))
                .andExpect(status().isForbidden());
        http.perform(post("/api/bpmn-process/validate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bpmn\":\"<a/>\"}"))
                .andExpect(status().isForbidden());
        http.perform(put("/api/bpmn-process/abc").contentType(MediaType.APPLICATION_JSON).content(json(null, "<x/>", 1)))
                .andExpect(status().isForbidden());
        // Nulla è stato scritto.
        doNothing().when(guard).requireAdmin();
        http.perform(get("/api/bpmn-process")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void gatewayDefaultIsNormalizedOnSaveAndOpen() throws Exception {
        String xml = "<bpmn2:definitions xmlns:bpmn2='http://www.omg.org/spec/BPMN/20100524/MODEL'>"
                + "<bpmn2:process id='p'><bpmn2:exclusiveGateway id='_g' default='_f2'/>"
                + "<bpmn2:sequenceFlow id='_f1' sourceRef='_g' targetRef='_e'/>"
                + "<bpmn2:sequenceFlow id='_f2' sourceRef='_g' targetRef='_e'/></bpmn2:process></bpmn2:definitions>";
        var created = http.perform(post("/api/bpmn-process").contentType(MediaType.APPLICATION_JSON).content(json("pg", xml, null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bpmn").value(org.hamcrest.Matchers.containsString("drools:dg=\"_f2\"")))
                .andExpect(jsonPath("$.validationIssues[0].code").value("GATEWAY_BRANCH_WITHOUT_CONDITION"))
                .andExpect(jsonPath("$.validationIssues[0].elementId").value("_f1"))
                .andReturn().getResponse().getContentAsString();
        String id = new com.fasterxml.jackson.databind.ObjectMapper().readTree(created).get("id").asText();
        http.perform(get("/api/bpmn-process/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.bpmn").value(org.hamcrest.Matchers.containsString("drools:dg=\"_f2\"")))
                .andExpect(jsonPath("$.validationIssues[0].elementId").value("_f1"));
    }

    @Test
    void identicalErrorDefinitionsAreDeduplicatedWhenDraftIsCreated() throws Exception {
        String xml = "<bpmn2:definitions xmlns:bpmn2='http://www.omg.org/spec/BPMN/20100524/MODEL'>"
                + "<bpmn2:error id='ERR_APPROVAL' errorCode='ERR_APPROVAL'/>"
                + "<bpmn2:error errorCode='ERR_APPROVAL' id='ERR_APPROVAL'/>"
                + "<bpmn2:process id='p'><bpmn2:boundaryEvent id='_catch'>"
                + "<bpmn2:errorEventDefinition errorRef='ERR_APPROVAL'/>"
                + "</bpmn2:boundaryEvent></bpmn2:process></bpmn2:definitions>";
        var response = http.perform(post("/api/bpmn-process").contentType(MediaType.APPLICATION_JSON)
                        .content(json("approval", xml, null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.validationIssues").isEmpty())
                .andReturn().getResponse().getContentAsString();
        var objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
        String id = objectMapper.readTree(response).get("id").asText();
        String savedBpmn = objectMapper.readTree(response).get("bpmn").asText();
        assertEquals(1, occurrences(savedBpmn, "<bpmn2:error "));
        assertEquals(1, occurrences(savedBpmn, "errorRef=\"ERR_APPROVAL\""));
        http.perform(get("/api/bpmn-process/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.bpmn").value(savedBpmn));
    }

    @Test
    void conflictingErrorDefinitionsArePreservedAndReported() throws Exception {
        String xml = "<bpmn2:definitions xmlns:bpmn2='http://www.omg.org/spec/BPMN/20100524/MODEL'>"
                + "<bpmn2:error id='ERR_APPROVAL' errorCode='ERR_APPROVAL'/>"
                + "<bpmn2:error id='ERR_APPROVAL' errorCode='OTHER'/>"
                + "</bpmn2:definitions>";
        var response = http.perform(post("/api/bpmn-process").contentType(MediaType.APPLICATION_JSON)
                        .content(json("approval-conflict", xml, null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.validationIssues[0].code").value("ERROR_DEFINITION_CONFLICT"))
                .andExpect(jsonPath("$.validationIssues[0].elementId").value("ERR_APPROVAL"))
                .andReturn().getResponse().getContentAsString();
        String savedBpmn = new com.fasterxml.jackson.databind.ObjectMapper().readTree(response).get("bpmn").asText();
        assertEquals(2, occurrences(savedBpmn, "<bpmn2:error "));
    }

    @Test
    void userTaskOwnershipWarningIncludesSeverityAndSurvivesMongoPersistence() throws Exception {
        String xml = "<bpmn2:definitions xmlns:bpmn2='http://www.omg.org/spec/BPMN/20100524/MODEL'>"
                + "<bpmn2:process id='p'><bpmn2:userTask id='_approve' name='Approve'/></bpmn2:process>"
                + "</bpmn2:definitions>";
        var response = http.perform(post("/api/bpmn-process").contentType(MediaType.APPLICATION_JSON)
                        .content(json("warn-process", xml, null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.validationIssues[0].code").value("USER_TASK_WITHOUT_ACTOR_GROUP"))
                .andExpect(jsonPath("$.validationIssues[0].severity").value("WARNING"))
                .andExpect(jsonPath("$.validationIssues[0].elementId").value("_approve"))
                .andReturn().getResponse().getContentAsString();
        String id = new com.fasterxml.jackson.databind.ObjectMapper().readTree(response).get("id").asText();
        http.perform(get("/api/bpmn-process/by-key/warn-process/versions")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].validationIssues[0].severity").value("WARNING"));
    }

    @Test
    void unsupportedNestedElementsAreReturnedAndRetainedAcrossDraftSaveAndRead() throws Exception {
        String xml = "<bpmn2:definitions xmlns:bpmn2='http://www.omg.org/spec/BPMN/20100524/MODEL'>"
                + "<bpmn2:process id='p'><bpmn2:subProcess id='nested'>"
                + "<bpmn2:serviceTask id='nested-service'/></bpmn2:subProcess></bpmn2:process>"
                + "</bpmn2:definitions>";
        var createdResponse = http.perform(post("/api/bpmn-process").contentType(MediaType.APPLICATION_JSON)
                        .content(json("unsupported-first", xml, null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.validationIssues[0].code").value("UNSUPPORTED_ELEMENT"))
                .andExpect(jsonPath("$.validationIssues[0].elementId").value("nested-service"))
                .andExpect(jsonPath("$.validationIssues[0].params.type").value("serviceTask"))
                // Il processo prende la chiave come id: il testo viene riscritto (virgolette doppie).
                .andExpect(jsonPath("$.bpmn").value(org.hamcrest.Matchers.containsString("<bpmn2:serviceTask id=\"nested-service\"/>")))
                .andExpect(jsonPath("$.bpmn").value(org.hamcrest.Matchers.containsString("id=\"unsupported-first\"")))
                .andReturn().getResponse().getContentAsString();
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        String id = mapper.readTree(createdResponse).get("id").asText();

        http.perform(get("/api/bpmn-process/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.validationIssues[0].elementId").value("nested-service"))
                .andExpect(jsonPath("$.bpmn").value(org.hamcrest.Matchers.containsString("id=\"nested-service\"")));

        String updatedXml = "<bpmn2:definitions xmlns:bpmn2='http://www.omg.org/spec/BPMN/20100524/MODEL'>"
                + "<bpmn2:process id='p'><bpmn2:subProcess id='nested'>"
                + "<bpmn2:task id='nested-log' name='Log'/></bpmn2:subProcess></bpmn2:process>"
                + "</bpmn2:definitions>";
        http.perform(put("/api/bpmn-process/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(json(null, updatedXml, 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revision").value(2))
                .andExpect(jsonPath("$.validationIssues[0].elementId").value("nested-log"))
                .andExpect(jsonPath("$.validationIssues[0].params.type").value("task"));
    }

    private static int occurrences(String text, String needle) {
        int count = 0;
        for (int from = 0; (from = text.indexOf(needle, from)) >= 0; from += needle.length()) count++;
        return count;
    }

    @Test
    void draftLifecycleOverHttp() throws Exception {
        var created = http.perform(post("/api/bpmn-process").contentType(MediaType.APPLICATION_JSON)
                        .content(json("sinergia.Approval", "<a/>", null)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.revision").value(1)).andExpect(jsonPath("$.creationUser").value("admin"))
                .andReturn().getResponse().getContentAsString();
        String id = new com.fasterxml.jackson.databind.ObjectMapper().readTree(created).get("id").asText();

        http.perform(post("/api/bpmn-process").contentType(MediaType.APPLICATION_JSON)
                        .content(json("sinergia.Approval", "<b/>", null)))
                .andExpect(status().isConflict()).andExpect(content().string("BPMN_PROCESS_DRAFT_ALREADY_EXISTS"));
        http.perform(post("/api/bpmn-process").contentType(MediaType.APPLICATION_JSON).content(json("../x", "<b/>", null)))
                .andExpect(status().isConflict()).andExpect(content().string("BPMN_PROCESS_KEY_INVALID"));
        http.perform(post("/api/bpmn-process").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"processKey\":\"p2\",\"bpmn\":\"\"}")).andExpect(status().isBadRequest());
        http.perform(post("/api/bpmn-process").contentType(MediaType.APPLICATION_JSON).content(json("p3", "<a>", null)))
                .andExpect(status().isConflict()).andExpect(content().string("BPMN_PROCESS_XML_INVALID"));

        http.perform(put("/api/bpmn-process/" + id).contentType(MediaType.APPLICATION_JSON).content(json(null, "<c/>", 1)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.revision").value(2)).andExpect(jsonPath("$.bpmn").value("<c/>"));
        http.perform(put("/api/bpmn-process/" + id).contentType(MediaType.APPLICATION_JSON).content(json(null, "<d/>", 1)))
                .andExpect(status().isConflict()).andExpect(content().string("BPMN_PROCESS_DRAFT_REVISION_CONFLICT"));
        http.perform(put("/api/bpmn-process/" + id).contentType(MediaType.APPLICATION_JSON).content(json(null, "<d/>", null)))
                .andExpect(status().isBadRequest());

        http.perform(get("/api/bpmn-process/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.bpmn").value("<c/>"));
        http.perform(get("/api/bpmn-process/" + id + "/status")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT")).andExpect(jsonPath("$.bpmn").doesNotExist());
        http.perform(get("/api/bpmn-process/by-key/sinergia.Approval/versions")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id)).andExpect(jsonPath("$[0].bpmn").doesNotExist());
        http.perform(get("/api/bpmn-process")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].processKey").value("sinergia.Approval"))
                .andExpect(jsonPath("$[0].draftId").value(id)).andExpect(jsonPath("$[0].draftRevision").value(2));
        http.perform(get("/api/bpmn-process/000000000000000000000000")).andExpect(status().isNotFound())
                .andExpect(content().string("BPMN_PROCESS_VERSION_NOT_FOUND"));
        http.perform(get("/api/bpmn-process/non-un-id")).andExpect(status().isNotFound());
    }
}
