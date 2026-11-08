package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import lombok.Data;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Una versione di un processo BPMN gestito da Sinergia: la bozza in modifica oppure una versione
 * già numerata (in pubblicazione, pubblicata o fallita).
 *
 * <p>Il numero di versione viene assegnato solo quando inizia la pubblicazione e non viene mai riusato,
 * nemmeno se la pubblicazione fallisce.
 */
@Data
public class BpmnProcessVersion {

    public enum Status {
        DRAFT, PUBLISHING, PUBLISHED, FAILED,
        /** Pubblicata e poi ritirata: il container è stato rimosso da KIE, il numero di versione resta usato. */
        UNPUBLISHED
    }

    public enum IssueSeverity {
        ERROR, WARNING
    }

    /** Problema rilevato dai controlli: codice stabile + parametri, mai testo già tradotto. */
    public record Issue(String code, String elementId, Map<String, String> params, IssueSeverity severity) {
        public Issue(String code, String elementId, Map<String, String> params) {
            this(code, elementId, params, IssueSeverity.ERROR);
        }

        public Issue {
            params = params == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(params));
            severity = severity == null ? IssueSeverity.ERROR : severity;
        }
    }

    private static final Pattern PROCESS_KEY = Pattern.compile("^[A-Za-z][A-Za-z0-9_.-]{0,99}$");

    private String id;
    private String processKey;
    private String name;
    private Status status;
    /** Assente (null) finché la versione è una bozza. */
    private Integer version;
    /** Incrementata a ogni salvataggio della bozza, per rilevare modifiche concorrenti. */
    private int revision;
    private String bpmn;
    private String svg;
    private List<Issue> validationIssues = new ArrayList<>();
    /** Valorizzato quando la versione è pubblicata. */
    private String containerId;
    private String failureCode;
    private String failureDetail;
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;
    private Date publishedDate;
    /** Valorizzati quando la versione viene ritirata dalla pubblicazione. */
    private Date unpublishedDate;
    private String unpublishedUser;

    public static String requireValidProcessKey(String processKey) {
        // La chiave diventa l'id del processo BPMN e il nome del suo file nel KJAR: niente punti finali o doppi.
        if (processKey == null || !PROCESS_KEY.matcher(processKey).matches()
                || processKey.endsWith(".") || processKey.contains("..")) {
            throw new BusinessRuleViolationException("Chiave del processo non valida",
                    BusinessExceptionErrorCode.BPMN_PROCESS_KEY_INVALID_ERROR_CODE);
        }
        return processKey;
    }
}
