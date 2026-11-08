package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.SinergiaDataBinding;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_NAME_NULL_ERROR_CODE;

/**
 * Variabili di processo che Sinergia passa a KIE: correlazione item↔istanza, esito dell'azione
 * e valori delle proprietà legate. Le variabili servono a leggere i dati nei gateway e a ritrovare
 * l'item: non sono mai una fonte di autorizzazione.
 */
public final class WorkflowVariables {

    public static final String ITEM_ID = "sinergiaItemId";
    public static final String ENTITY_NAME = "sinergiaEntityName";
    public static final String COLLECTION = "sinergiaCollection";
    public static final String TENANT_ID = "sinergiaTenantId";
    /** Variabile dell'esito scelto dall'azione (U4). */
    public static final String OUTCOME = "esito";

    private static final Pattern VARIABLE_NAME = Pattern.compile("[A-Za-z][A-Za-z0-9_]*");

    private WorkflowVariables() {
    }

    /** Variabili riservate per ritrovare l'item partendo dall'istanza; l'ObjectId è sempre l'hex completo. */
    public static Map<String, Object> correlation(ObjectId itemId, String entityName, String collection, String tenantId) {
        Map<String, Object> variables = new LinkedHashMap<>();
        if (itemId != null) {
            variables.put(ITEM_ID, itemId.toHexString());
        }
        if (entityName != null) {
            variables.put(ENTITY_NAME, entityName);
        }
        if (collection != null) {
            variables.put(COLLECTION, collection);
        }
        if (tenantId != null) {
            variables.put(TENANT_ID, tenantId);
        }
        return variables;
    }

    /**
     * Copia i soli valori delle proprietà dichiarate. Mai l'item intero. Valori nulli, mappe e tipi
     * non scalari sono omessi: un legame non risolvibile non deve bloccare il processo né portare dati
     * non convertiti esplicitamente.
     */
    public static Map<String, Object> boundValues(List<SinergiaDataBinding> bindings, Map<String, Object> itemData) {
        Map<String, Object> variables = new LinkedHashMap<>();
        if (bindings == null || itemData == null) {
            return variables;
        }
        for (SinergiaDataBinding binding : bindings) {
            Object converted = convert(itemData.get(binding.getPropertyName()));
            if (converted != null) {
                variables.put(binding.getVariableName(), converted);
            }
        }
        return variables;
    }

    static Object convert(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String || value instanceof Number || value instanceof Boolean) {
            return value;
        }
        if (value instanceof Date date) {
            return date.toInstant().toString();
        }
        if (value instanceof Instant instant) {
            return instant.toString();
        }
        if (value instanceof ObjectId id) {
            return id.toHexString();
        }
        if (value instanceof Collection<?> collection) {
            List<Object> out = new ArrayList<>();
            for (Object element : collection) {
                Object converted = convert(element);
                if (converted == null) {
                    return null;
                }
                out.add(converted);
            }
            return out;
        }
        return null;
    }

    /** Verifica i legami dichiarati dall'amministratore. Un legame ambiguo o riservato blocca il salvataggio. */
    public static void validate(List<SinergiaDataBinding> bindings, SinergiaEntity entity) {
        if (bindings == null || bindings.isEmpty()) {
            return;
        }
        Set<String> properties = new HashSet<>();
        if (entity != null && entity.getProperties() != null) {
            for (SinergiaProperty property : entity.getProperties()) {
                properties.add(property.getPropertyName());
            }
        }
        Set<String> variables = new HashSet<>();
        for (SinergiaDataBinding binding : bindings) {
            String property = binding.getPropertyName();
            String variable = binding.getVariableName();
            if (property == null || property.isBlank() || variable == null || variable.isBlank()) {
                throw invalid("Ogni legame richiede proprietà e variabile.");
            }
            if (!VARIABLE_NAME.matcher(variable).matches()) {
                throw invalid("Nome variabile non valido: '" + variable + "' (lettere, cifre e _, iniziale alfabetica).");
            }
            String lower = variable.toLowerCase();
            if (lower.startsWith("sinergia") || lower.equals(OUTCOME)) {
                throw invalid("Nome variabile riservato: '" + variable + "'.");
            }
            if (!variables.add(variable)) {
                throw invalid("Variabile collegata più volte: '" + variable + "'.");
            }
            if (!properties.contains(property)) {
                throw invalid("Proprietà inesistente nell'entità: '" + property + "'.");
            }
        }
    }

    /** Nome variabile valido per l'esito di un'azione (testo libero ma non vuoto, senza spazi laterali). */
    public static String normalizeOutcome(String outcome) {
        return outcome == null || outcome.isBlank() ? null : outcome.trim();
    }

    private static BusinessRuleViolationException invalid(String message) {
        return new BusinessRuleViolationException(message, BUSINESS_RULE_VIOLATION_NAME_NULL_ERROR_CODE);
    }
}
