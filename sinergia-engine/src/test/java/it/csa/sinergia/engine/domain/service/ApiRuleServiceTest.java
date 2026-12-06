package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.FileUseCase;
import it.csa.sinergia.engine.application.inputport.ItemSaveUseCase;
import it.csa.sinergia.engine.application.inputport.NoteAndAttachmentUseCase;
import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Rule;
import it.csa.sinergia.engine.infrastructure.codengine.JaninoCodeEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Le regole API sono eseguite davvero con Janino: i test fissano che la regola riceve solo l'SDK
 * legato all'identità verificata, che l'identità inviata dal chiamante è scartata e che regola
 * mancante, uso diverso o esito non conforme sono errori espliciti.
 */
class ApiRuleServiceTest {

    private static final String TENANT = "master";
    private RuleUseCase rules;
    private ExternalIntakeService intake;
    private ApiRuleService service;
    private SinergiaSDKUseCase sdkUseCase;
    private ItemSaveUseCase itemSave;
    private final Map<String, Object> user = new LinkedHashMap<>(Map.of(
            "currentProfile", "p-svc", "currentUser", "svc", "currentRole", "r1", "currentGroup", "g1"));

    @BeforeEach
    void setUp() {
        rules = mock(RuleUseCase.class);
        intake = mock(ExternalIntakeService.class);
        sdkUseCase = mock(SinergiaSDKUseCase.class);
        itemSave = mock(ItemSaveUseCase.class);
        service = new ApiRuleService(rules, new JaninoCodeEngine(new SinergiaSDKImpl(sdkUseCase, itemSave,
                mock(FileUseCase.class), mock(NoteAndAttachmentUseCase.class), mock(SinergiaEntityUseCase.class), mock(it.csa.sinergia.engine.application.inputport.ItemHierarchyMoveUseCase.class), mock(it.csa.sinergia.engine.application.inputport.ItemUseCase.class))), intake);
    }

    private void rule(String name, Rule.ZoonRuleUsage usage, String code) {
        Rule rule = new Rule();
        rule.setName(name);
        rule.setUsage(usage);
        rule.setCode(code);
        when(rules.findByName(name, TENANT)).thenReturn(rule);
    }

    private static String ruleSource(String name, String body) {
        return "import it.csa.sinergia.engine.application.outputport.SinergiaSDK;\n"
                + "import java.util.*;\n"
                + "public class " + name + " {\n"
                + "  public Object run(Map parameters) {\n"
                + "    SinergiaSDK api = (SinergiaSDK) parameters.get(\"sinergiaSDK\");\n"
                + "    Map input = (Map) parameters.get(\"input\");\n"
                + body
                + "  }\n}\n";
    }

    @Test
    void createRuleUsesTheVerifiedIdentityAndDiscardsTheCallerOne() {
        rule("CreaDocumento", Rule.ZoonRuleUsage.API, ruleSource("CreaDocumento",
"    Map fields = (Map) input.get(\"fields\");\n"
                + "    Map created = api.createItem(\"Documento\", \"id_documento\", fields);\n"
                + "    Map out = new HashMap();\n"
                + "    out.put(\"status\", Integer.valueOf(201));\n"
                + "    out.put(\"code\", created.get(\"outcome\"));\n"
                + "    out.put(\"data\", created);\n"
                + "    return out;\n"));
        when(intake.create(eq("Documento"), eq("id_documento"), any(), eq(TENANT), any()))
                .thenReturn(Map.of("outcome", "CREATED", "itemId", "abc"));

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("fields", Map.of("id_documento", "D-1"));
        input.put("currentUserInfo", Map.of("currentProfile", "intruso"));
        input.put("tenantId", "altro");
        input.put("sinergiaSDK", "x");

        ApiRuleService.Result result = service.execute("CreaDocumento", input, null, 1000, TENANT, user, "svc");

        assertEquals(201, result.status());
        assertEquals("CREATED", result.code());
        assertEquals("abc", result.data().get("itemId"));
        assertNull(result.file());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> identity = ArgumentCaptor.forClass(Map.class);
        verify(intake).create(eq("Documento"), eq("id_documento"), eq(Map.of("id_documento", "D-1")), eq(TENANT),
                identity.capture());
        assertEquals("p-svc", identity.getValue().get("currentProfile"));
        assertEquals("svc", identity.getValue().get("currentUser"));
    }

    @Test
    void reservedInputKeysNeverReachTheRule() {
        rule("Echo", Rule.ZoonRuleUsage.API, ruleSource("Echo",
                "    Map out = new HashMap();\n"
                + "    out.put(\"status\", Integer.valueOf(200));\n"
                + "    out.put(\"code\", \"OK\");\n"
                + "    Map data = new HashMap();\n"
                + "    data.put(\"keys\", new TreeSet(input.keySet()).toString());\n"
                + "    data.put(\"caller\", api.getCaller().get(\"profileId\"));\n"
                + "    out.put(\"data\", data);\n"
                + "    return out;\n"));
        Map<String, Object> input = new LinkedHashMap<>(Map.of("a", 1, "tenantId", "x", "currentProfile", "y",
                "fileId", "z", "sinergiaApi", "w", "sinergiaSDK", "v"));

        ApiRuleService.Result result = service.execute("Echo", input, null, 1000, TENANT, user, "svc");

        assertEquals("[a]", result.data().get("keys"));
        assertEquals("p-svc", result.data().get("caller"));
    }

    @Test
    void uploadedFileIsReachableOnlyThroughItsId() {
        rule("Allega", Rule.ZoonRuleUsage.API, ruleSource("Allega",
                "    String fileId = (String) parameters.get(\"fileId\");\n"
                + "    Map attached = api.attachFile(fileId, \"Documento\", \"id_documento\", (String) input.get(\"id\"),\n"
                + "        \"documentoAsset\", \"dimensione_byte\", \"hash\", \"hash_algoritmo\", null);\n"
                + "    Map out = new HashMap();\n"
                + "    out.put(\"status\", Integer.valueOf(201));\n"
                + "    out.put(\"code\", \"FILE_ATTACHED\");\n"
                + "    out.put(\"data\", attached);\n"
                + "    return out;\n"));
        byte[] content = "contenuto".getBytes(StandardCharsets.UTF_8);
        when(intake.attachFile(any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Map.of("outcome", "FILE_ATTACHED"));

        ApiRuleService.Result result = service.execute("Allega", Map.of("id", "D-1"),
                new ApiRuleService.Upload("a.pdf", content), 1000, TENANT, user, "svc");

        assertEquals(201, result.status());
        verify(intake).attachFile(eq("Documento"), eq("id_documento"), eq("D-1"), eq("documentoAsset"), isNull(),
                eq(new ExternalIntakeService.FileExpectation("dimensione_byte", "hash", "hash_algoritmo")),
                eq("a.pdf"), same(content), eq(TENANT), any());
    }

    @Test
    void attachWithoutUploadOrWithAnotherIdIsRejected() {
        rule("AllegaSbagliato", Rule.ZoonRuleUsage.API, ruleSource("AllegaSbagliato",
                "    api.attachFile(\"inventato\", \"Documento\", \"id_documento\", \"D-1\", \"c\", \"s\", \"h\", \"a\", null);\n"
                + "    return null;\n"));
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class, () -> service.execute(
                "AllegaSbagliato", Map.of(), new ApiRuleService.Upload("a.pdf", new byte[]{1}), 1000, TENANT, user, "svc"));
        assertEquals(400, ex.getStatus());
        assertEquals("FILE_REQUIRED", ex.getCode());
        verifyNoInteractions(intake);
    }

    @Test
    void downloadChosenByTheRuleBecomesTheResponseOnlyOnSuccess() {
        rule("Scarica", Rule.ZoonRuleUsage.API, ruleSource("Scarica",
                "    api.downloadFile(\"Documento\", \"id_documento\", \"D-1\", \"documentoAsset\", \"a1\");\n"
                + "    Map out = new HashMap();\n"
                + "    out.put(\"status\", input.get(\"status\"));\n"
                + "    out.put(\"code\", \"FILE\");\n"
                + "    return out;\n"));
        when(intake.download(eq("Documento"), eq("id_documento"), eq("D-1"), eq("documentoAsset"), eq("a1"), eq(500L),
                eq(TENANT), any())).thenReturn(new ExternalIntakeService.DownloadedFile("x.pdf", new byte[]{7, 8}));

        ApiRuleService.Result ok = service.execute("Scarica", Map.of("status", 200), null, 500, TENANT, user, "svc");
        assertNotNull(ok.file());
        assertEquals("x.pdf", ok.file().fileName());

        ApiRuleService.Result refused = service.execute("Scarica", Map.of("status", 409), null, 500, TENANT, user, "svc");
        assertNull(refused.file());
    }

    @Test
    void intakeRejectionsPropagateWithTheirStatus() {
        rule("Leggi", Rule.ZoonRuleUsage.API, ruleSource("Leggi",
                "    return api.readItem(\"Documento\", \"id_documento\", \"X\", \"documentoAsset\");\n"));
        when(intake.read(any(), any(), any(), any(), any(), any())).thenThrow(new IntakeRejectedException(404, "ITEM_NOT_FOUND"));

        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> service.execute("Leggi", Map.of(), null, 1, TENANT, user, "svc"));
        assertEquals(404, ex.getStatus());
        assertEquals("ITEM_NOT_FOUND", ex.getCode());
    }

    @Test
    void missingRuleAndRulesWithAnotherUsageAreIndistinguishable() {
        when(rules.findByName("Inesistente", TENANT)).thenThrow(new ResourceNotFoundBusinessException("x", "y"));
        rule("Interna", Rule.ZoonRuleUsage.ACTION, ruleSource("Interna", "    return null;\n"));

        for (String name : List.of("Inesistente", "Interna", "../x", "")) {
            IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                    () -> service.execute(name, Map.of(), null, 1, TENANT, user, "svc"));
            assertEquals(404, ex.getStatus(), name);
            assertEquals("RULE_NOT_FOUND", ex.getCode(), name);
        }
    }

    @Test
    void emptyOrMalformedResultsAreErrors() {
        assertInvalid(null);
        assertInvalid(Map.of());
        assertInvalid("testo");
        assertInvalid(Map.of("status", 200));
        assertInvalid(Map.of("status", 99, "code", "OK"));
        assertInvalid(Map.of("status", 700, "code", "OK"));
        assertInvalid(Map.of("status", "200", "code", "OK"));
        assertInvalid(Map.of("status", 200, "code", "minuscolo"));
        assertInvalid(Map.of("status", 200, "code", "OK", "data", List.of(1)));
        ApiRuleService.Result result = ApiRuleService.toResult("r", Map.of("status", 204, "code", "NO_CONTENT"), null);
        assertEquals(204, result.status());
        assertEquals(Map.of(), result.data());
    }

    @Test
    void compilationErrorsAreExplicit() {
        rule("Rotta", Rule.ZoonRuleUsage.API, "public class Rotta { non compila }");
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> service.execute("Rotta", Map.of(), null, 1, TENANT, user, "svc"));
        assertEquals(500, ex.getStatus());
        assertEquals("RULE_NOT_EXECUTABLE", ex.getCode());
    }

    @Test
    void genericMethodsWithoutControlsAreDisabledAndExecuteNothing() {
        Map<String, String> calls = new LinkedHashMap<>();
        calls.put("Cerca", "api.search(new it.csa.sinergia.engine.domain.model.search.SearchCriteria(), \"documentInstances\", parameters);");
        calls.put("Leggi", "api.getItemById(\"6ad77a87d0c364289b6d97f4\", \"documentInstances\", parameters);");
        calls.put("PerCampo", "api.getItemByField(\"documentInstances\", \"id_documento\", \"D-1\", parameters);");
        calls.put("Salva", "api.saveItem(new it.csa.sinergia.engine.domain.model.Item());");
        calls.put("Aggiorna", "api.updateItem(\"6ad77a87d0c364289b6d97f4\", \"documentInstances\", input, parameters);");
        calls.put("Cancella", "api.deleteItemById(\"6ad77a87d0c364289b6d97f4\", \"documentInstances\", parameters);");
        calls.put("AltraRegola", "api.executeRule(\"Interna\", parameters);");
        calls.put("Mail", "api.sendMailTemplate(\"a@b.it\", \"t\");");
        calls.put("Carica", "api.uploadFile(\"a\", \"pdf\", new byte[]{1}, parameters);");
        calls.put("Entita", "api.getEntityDefinition(\"document\", parameters);");
        calls.put("Profilo", "api.setCurrentProfile(\"admin\", new it.csa.sinergia.engine.domain.model.Item());");
        for (Map.Entry<String, String> call : calls.entrySet()) {
            rule(call.getKey(), Rule.ZoonRuleUsage.API, ruleSource(call.getKey(),
                    "    try {\n      " + call.getValue() + "\n    } catch (Exception e) {\n"
                    + "      throw (RuntimeException) e;\n    }\n    return null;\n"));
            Map<String, Object> input = new LinkedHashMap<>(Map.of("data", "x"));
            input.put("tenantId", "altro");
            IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                    () -> service.execute(call.getKey(), input, null, 1, TENANT, user, "svc"), call.getKey());
            assertEquals(500, ex.getStatus(), call.getKey());
            assertEquals("SDK_METHOD_NOT_AVAILABLE_IN_API", ex.getCode(), call.getKey());
        }
        verifyNoInteractions(sdkUseCase, itemSave, intake);
    }

    @Test
    void theRuleCannotReachTheUnrestrictedImplementation() {
        rule("Cast", Rule.ZoonRuleUsage.API, "import java.util.*;\n"
                + "public class Cast {\n  public Object run(Map parameters) {\n"
                + "    Object sdk = parameters.get(\"sinergiaSDK\");\n"
                + "    Map out = new HashMap();\n    out.put(\"status\", Integer.valueOf(200));\n"
                + "    out.put(\"code\", sdk instanceof it.csa.sinergia.engine.domain.service.SinergiaSDKImpl ? \"IMPL\" : \"PROXY\");\n"
                + "    return out;\n  }\n}\n");
        assertEquals("PROXY", service.execute("Cast", Map.of(), null, 1, TENANT, user, "svc").code());
    }

    /** Le quattro regole di esempio della wiki, compilate ed eseguite così come sono pubblicate. */
    @Test
    void wikiDocumentRulesRunWithTheRestrictedSdk() throws Exception {
        java.nio.file.Path dir = java.nio.file.Path.of("../sinergia-wiki/esempi-regole/api");
        org.junit.jupiter.api.Assumptions.assumeTrue(java.nio.file.Files.isDirectory(dir), "wiki non presente");
        for (String name : List.of("ApiCreaDocumento", "ApiAllegaFileDocumento", "ApiLeggiDocumento", "ApiScaricaFileDocumento")) {
            rule(name, Rule.ZoonRuleUsage.API, java.nio.file.Files.readString(dir.resolve(name + ".java")));
        }
        when(intake.create(eq("document"), eq("id_documento"), any(), eq(TENANT), any()))
                .thenReturn(new LinkedHashMap<>(Map.of("outcome", "CREATED", "itemId", "i1")));
        when(intake.attachFile(eq("document"), eq("id_documento"), eq("D-1"), eq("AssetDocument"), eq("titolo"),
                any(), eq("a.pdf"), any(), eq(TENANT), any())).thenReturn(Map.of("outcome", "FILE_ATTACHED", "assetId", "a1"));
        when(intake.read(eq("document"), eq("id_documento"), eq("D-1"), eq("AssetDocument"), eq(TENANT), any()))
                .thenReturn(Map.of("outcome", "DOCUMENT", "itemId", "i1"));
        when(intake.download(eq("document"), eq("id_documento"), eq("D-1"), eq("AssetDocument"), eq("a1"), eq(100L),
                eq(TENANT), any())).thenReturn(new ExternalIntakeService.DownloadedFile("a.pdf", new byte[]{1, 2}));

        ApiRuleService.Result created = service.execute("ApiCreaDocumento", Map.of("id_documento", "D-1"), null, 100, TENANT, user, "svc");
        assertEquals(201, created.status());
        assertEquals("CREATED", created.code());
        ApiRuleService.Result attached = service.execute("ApiAllegaFileDocumento", Map.of("id_documento", "D-1"),
                new ApiRuleService.Upload("a.pdf", new byte[]{1, 2}), 100, TENANT, user, "svc");
        assertEquals(201, attached.status());
        assertEquals("FILE_ATTACHED", attached.code());
        ApiRuleService.Result read = service.execute("ApiLeggiDocumento", Map.of("id_documento", "D-1"), null, 100, TENANT, user, "svc");
        assertEquals("DOCUMENT", read.code());
        ApiRuleService.Result file = service.execute("ApiScaricaFileDocumento",
                Map.of("id_documento", "D-1", "id_file", "a1"), null, 100, TENANT, user, "svc");
        assertEquals(200, file.status());
        assertEquals("a.pdf", file.file().fileName());

        IntakeRejectedException missing = assertThrows(IntakeRejectedException.class, () -> service.execute(
                "ApiCreaDocumento", Map.of(), null, 100, TENANT, user, "svc"));
        assertEquals("DOCUMENT_ID_REQUIRED", missing.getCode());
        verifyNoInteractions(sdkUseCase, itemSave);
    }

    private static void assertInvalid(Object outcome) {
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class,
                () -> ApiRuleService.toResult("r", outcome, null));
        assertEquals(500, ex.getStatus());
        assertEquals("RULE_RESULT_INVALID", ex.getCode());
    }
}
