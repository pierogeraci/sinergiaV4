package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;

/**
 * Configurazione per entità della sola colonna Cartelle, non del suo valore.
 * hidden=true significa colonna nascondibile, non inverso di visible.
 * I null sono ammessi nelle richieste parziali: conservano il valore persistito.
 */
public record FoldersColumnConfig(Boolean visible, Boolean hidden) {

    public static final String INVALID_CONFIGURATION = "INVALID_FOLDERS_COLUMN_CONFIG";

    public static FoldersColumnConfig resolve(FoldersColumnConfig requested, FoldersColumnConfig persisted) {
        Boolean visible = requested == null ? null : requested.visible();
        Boolean hidden = requested == null ? null : requested.hidden();
        if (visible == null && persisted != null) visible = persisted.visible();
        if (hidden == null && persisted != null) hidden = persisted.hidden();
        boolean effectiveVisible = Boolean.TRUE.equals(visible);
        boolean effectiveHidden = !Boolean.FALSE.equals(hidden);
        if (!effectiveVisible && !effectiveHidden) {
            throw new BusinessRuleViolationException(
                    "La colonna Cartelle non può essere permanente e inizialmente invisibile",
                    INVALID_CONFIGURATION);
        }
        return new FoldersColumnConfig(effectiveVisible, effectiveHidden);
    }
}
