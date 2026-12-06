package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.outputport.CodeEngineOutPort;
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Rule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.InvocationTargetException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

/**
 * Esegue le regole con uso {@code API} invocate da sinergia-api per conto di una chiave di
 * integrazione. Solo le regole di quell'uso sono raggiungibili; regola mancante, uso diverso ed
 * esito non conforme sono errori espliciti, mai una risposta vuota.
 *
 * <p>Parametri ricevuti dalla regola:</p>
 * <ul>
 *   <li>{@code input}: oggetto JSON inviato dal chiamante (non fidato, senza le chiavi riservate);</li>
 *   <li>{@code fileId}: id del file caricato in multipart, se presente;</li>
 *   <li>{@code sinergiaSDK}: l'SDK vincolato all'identità verificata, con attivi solo i metodi
 *       dell'uso API (gli altri rispondono {@code SDK_METHOD_NOT_AVAILABLE_IN_API});</li>
 *   <li>{@code logger}.</li>
 * </ul>
 *
 * <p>La regola restituisce una mappa {@code {status, code, data}}: {@code status} è lo stato HTTP
 * (200-599), {@code code} un codice stabile, {@code data} un oggetto facoltativo.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class ApiRuleService {

    public static final String PARAM_INPUT = "input";
    public static final String PARAM_FILE_ID = "fileId";
    /** Nome del vecchio SDK dedicato: resta riservato perché il chiamante non lo possa simulare. */
    static final String LEGACY_API_SDK = "sinergiaApi";

    /** Chiavi che il chiamante non può inviare: identità e oggetti forniti dall'engine. */
    static final Set<String> RESERVED_INPUT_KEYS = Set.of(TENANT_ID, CURRENT_USER_INFO, CURRENT_USER,
            CURRENT_PROFILE, CURRENT_GROUP, CURRENT_ROLE, SINERGIA_SDK, RULE_LOGGER, LEGACY_API_SDK, PARAM_FILE_ID,
            ITEM_LIST, CONTAINER_ID, PROCESS_ID);

    private static final java.util.regex.Pattern CODE = java.util.regex.Pattern.compile("[A-Z][A-Z0-9_]{0,63}");

    private final RuleUseCase rules;
    private final CodeEngineOutPort codeEngine;
    private final ExternalIntakeService intake;

    /** Esito della regola: stato, codice, dati ed eventuale file da restituire. */
    public record Result(int status, String code, Map<String, Object> data,
                         ExternalIntakeService.DownloadedFile file) {}

    /** File caricato dal chiamante (null se la richiesta è JSON). */
    public record Upload(String fileName, byte[] content) {}

    public Result execute(String ruleName, Map<String, Object> input, Upload upload, long maxDownloadBytes,
                          String tenantId, Map<String, Object> userInfo, String username) {
        if (ruleName == null || !ruleName.matches("[A-Za-z_$][A-Za-z0-9_$]{0,127}")) {
            throw new IntakeRejectedException(404, "RULE_NOT_FOUND");
        }
        Rule rule;
        try {
            rule = rules.findByName(ruleName, tenantId);
        } catch (ResourceNotFoundBusinessException e) {
            throw new IntakeRejectedException(404, "RULE_NOT_FOUND");
        }
        if (rule == null || rule.getUsage() != Rule.ZoonRuleUsage.API) {
            // Indistinguibile da una regola inesistente: non rivela le regole interne.
            throw new IntakeRejectedException(404, "RULE_NOT_FOUND");
        }

        Map<String, Object> safeInput = new LinkedHashMap<>();
        if (input != null) {
            input.forEach((key, value) -> {
                if (!RESERVED_INPUT_KEYS.contains(key)) safeInput.put(key, value);
            });
        }
        ApiRuleContext.UploadedFile uploaded = upload == null ? null
                : new ApiRuleContext.UploadedFile(UUID.randomUUID().toString(), upload.fileName(), upload.content());
        Map<String, String> caller = new LinkedHashMap<>();
        caller.put("tenantId", tenantId);
        caller.put("username", username);
        caller.put("profileId", String.valueOf(userInfo.get(CURRENT_PROFILE)));
        ApiRuleContext context = new ApiRuleContext(intake, tenantId, userInfo, caller, uploaded, maxDownloadBytes);

        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put(PARAM_INPUT, safeInput);
        if (uploaded != null) parameters.put(PARAM_FILE_ID, uploaded.fileId());

        Object outcome;
        try {
            outcome = codeEngine.executeApiRule(rule.getName(), rule.getCode(), parameters, context);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            if (cause instanceof RuntimeException runtime) throw runtime;
            if (cause instanceof OutOfMemoryError) {
                // Troppi file grandi in memoria nello stesso momento: il chiamante può riprovare.
                log.error("Regola API '{}': memoria esaurita durante l'esecuzione", ruleName);
                throw new IntakeRejectedException(503, "INSUFFICIENT_MEMORY");
            }
            log.error("Regola API '{}': errore durante l'esecuzione", ruleName, cause);
            throw new IntakeRejectedException(500, "RULE_EXECUTION_FAILED");
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("Regola API '{}' non compilabile o non invocabile: {}", ruleName, e.getMessage());
            throw new IntakeRejectedException(500, "RULE_NOT_EXECUTABLE");
        }
        return toResult(ruleName, outcome, context.responseFile());
    }

    @SuppressWarnings("unchecked")
    static Result toResult(String ruleName, Object outcome, ExternalIntakeService.DownloadedFile file) {
        if (!(outcome instanceof Map<?, ?> map) || map.isEmpty()) {
            log.warn("Regola API '{}': esito vuoto o non conforme", ruleName);
            throw new IntakeRejectedException(500, "RULE_RESULT_INVALID");
        }
        Object rawStatus = map.get("status");
        Object rawCode = map.get("code");
        Object rawData = map.get("data");
        int status;
        if (rawStatus instanceof Number number && number.doubleValue() == number.intValue()) {
            status = number.intValue();
        } else {
            throw invalid(ruleName, "status");
        }
        if (status < 200 || status > 599) throw invalid(ruleName, "status");
        if (!(rawCode instanceof String code) || !CODE.matcher(code).matches()) throw invalid(ruleName, "code");
        Map<String, Object> data;
        if (rawData == null) {
            data = Map.of();
        } else if (rawData instanceof Map<?, ?> dataMap) {
            data = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : dataMap.entrySet()) {
                if (!(entry.getKey() instanceof String)) throw invalid(ruleName, "data");
                data.put((String) entry.getKey(), entry.getValue());
            }
        } else {
            throw invalid(ruleName, "data");
        }
        boolean success = status >= 200 && status < 300;
        return new Result(status, code, data, success ? file : null);
    }

    private static IntakeRejectedException invalid(String ruleName, String field) {
        log.warn("Regola API '{}': campo '{}' dell'esito non valido", ruleName, field);
        return new IntakeRejectedException(500, "RULE_RESULT_INVALID", Map.of("field", field));
    }
}
