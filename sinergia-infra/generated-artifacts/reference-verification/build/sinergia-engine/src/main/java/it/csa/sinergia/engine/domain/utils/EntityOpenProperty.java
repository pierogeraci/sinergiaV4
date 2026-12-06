package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.SinergiaProperty.ZoonPropertyType;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

/**
 * Regole del campo scelto per l'azione Apri ({@link SinergiaEntity#getOpenPropertyName()}).
 *
 * <p>La scelta è un nome tecnico sull'entità: deve indicare una proprietà di primo livello,
 * mostrata come colonna, scalare e non multipla. Le verifiche lavorano sull'elenco di proprietà
 * che sta per essere persistito, così da respingere la richiesta prima di qualunque scrittura.</p>
 */
public final class EntityOpenProperty {

    /** Tipi con un valore singolo rappresentabile come testo cliccabile nella cella. */
    private static final Set<ZoonPropertyType> ELIGIBLE_TYPES = EnumSet.of(
            ZoonPropertyType.STRING, ZoonPropertyType.LONG, ZoonPropertyType.DOUBLE,
            ZoonPropertyType.BOOLEAN, ZoonPropertyType.DATE);

    private EntityOpenProperty() {
    }

    /** Motivo di inidoneità, oppure {@code null} se la proprietà può essere scelta per Apri. */
    public static String ineligibilityReason(SinergiaProperty property) {
        if (property == null) return "proprietà assente";
        if (SystemProperties.isSystemName(property.getPropertyName())) return "è un campo di sistema";
        if (property.getStructuredId() != null) return "appartiene a una proprietà strutturata";
        if (!property.isTableColumn()) return "non è una colonna della tabella";
        if (Boolean.TRUE.equals(property.getMultiple())) return "accetta più valori";
        if (Boolean.TRUE.equals(property.getMultipleLookup())) return "è un riferimento multiplo";
        if (property.getType() == null || !ELIGIBLE_TYPES.contains(property.getType())) {
            return "il tipo " + property.getType() + " non è ammesso";
        }
        return null;
    }

    public static boolean isEligible(SinergiaProperty property) {
        return ineligibilityReason(property) == null;
    }

    /** Proprietà di primo livello con il nome indicato, se presente. */
    public static Optional<SinergiaProperty> findTopLevel(List<SinergiaProperty> properties, String name) {
        if (properties == null || name == null) return Optional.empty();
        return properties.stream()
                .filter(p -> p != null && p.getStructuredId() == null && name.equals(p.getPropertyName()))
                .findFirst();
    }

    /**
     * Verifica la scelta rispetto alle proprietà che saranno persistite. Una scelta nulla
     * (nessun campo per Apri) è sempre valida: le entità esistenti non sono obbligate a sceglierne uno.
     */
    public static void validate(String openPropertyName, List<SinergiaProperty> properties, String entityName) {
        if (openPropertyName == null) return;
        SinergiaProperty property = findTopLevel(properties, openPropertyName).orElseThrow(() ->
                new BusinessRuleViolationException("Il campo per Apri '" + openPropertyName
                        + "' non è un campo di primo livello dell'entità " + entityName,
                        BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_NOT_FOUND_ERROR_CODE));
        String reason = ineligibilityReason(property);
        if (reason != null) {
            throw new BusinessRuleViolationException("Il campo '" + openPropertyName
                    + "' non può essere usato per Apri nell'entità " + entityName + ": " + reason,
                    BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_NOT_ELIGIBLE_ERROR_CODE);
        }
    }

    /** Il nome scelto per Apri coincide con questa proprietà di primo livello dell'entità. */
    public static boolean isSelected(SinergiaEntity entity, SinergiaProperty property) {
        return entity != null && property != null && property.getStructuredId() == null
                && entity.getOpenPropertyName() != null
                && entity.getOpenPropertyName().equals(property.getPropertyName());
    }

    /** Errore per una modifica o cancellazione che lascerebbe un'entità senza un campo Apri valido. */
    public static BusinessRuleViolationException inUse(String propertyName, String entityName, String change) {
        return new BusinessRuleViolationException("Il campo '" + propertyName + "' è usato per Apri nell'entità "
                + entityName + ": scegliere un altro campo o rimuovere la scelta prima di " + change,
                BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_IN_USE_ERROR_CODE);
    }
}
