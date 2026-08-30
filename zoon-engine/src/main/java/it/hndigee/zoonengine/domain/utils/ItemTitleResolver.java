package it.hndigee.zoonengine.domain.utils;

import it.hndigee.zoonengine.domain.model.ZoonProperty;
import it.hndigee.zoonengine.domain.model.ZoonEntity;

import java.util.Map;

import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.PROPERTY_TITLE;

/**
 * Risolve il titolo di un item.
 *
 * <p>{@code data.title} viene inizializzato a null alla creazione dell'item e non è mai
 * valorizzato in scrittura: nessun percorso di salvataggio lo popola. Chi ha bisogno di un
 * titolo (la colonna "Titolo" dei risultati di ricerca, le regole di validazione) deve quindi
 * ricavarlo dalla prima proprietà stringa ricercabile non vuota dell'entità, tipicamente
 * {@code titolo}.</p>
 *
 * <p>La logica sta qui, e non duplicata nei singoli servizi, perché lettura e validazione
 * devono mostrare all'utente lo stesso titolo: se divergessero, una regola potrebbe rifiutare
 * un titolo diverso da quello che l'utente vede in elenco.</p>
 */
public final class ItemTitleResolver {

    private ItemTitleResolver() {
    }

    /**
     * @return il titolo ricavato dalle proprietà dell'entità, altrimenti quello eventualmente
     * presente in {@code data}, oppure {@code null} se non è possibile ricavarne uno.
     */
    public static String resolve(Map<String, Object> data, ZoonEntity zoonEntity) {
        if (data == null) {
            return null;
        }
        String titleFromProperties = resolveFromProperties(data, zoonEntity);
        if (titleFromProperties != null) {
            return titleFromProperties;
        }
        Object title = data.get(PROPERTY_TITLE);
        return title instanceof String text && !text.isBlank() ? text : null;
    }

    /**
     * Ricava il titolo dalla prima proprietà stringa ricercabile non vuota dell'entità,
     * ignorando il valore eventualmente presente in {@code data.title}.
     *
     * <p>Le proprietà hanno la precedenza sul campo {@code title} perché quest'ultimo non viene
     * mai aggiornato in scrittura: un valore trovato lì è il residuo di un salvataggio precedente
     * e non riflette quello che l'utente ha appena scritto nel form. Darvi retta significherebbe,
     * per esempio, validare il titolo vecchio invece di quello nuovo.</p>
     *
     * @return il titolo ricavato dalle proprietà, oppure {@code null} se nessuna è valorizzata.
     */
    public static String resolveFromProperties(Map<String, Object> data, ZoonEntity zoonEntity) {
        if (data == null || zoonEntity == null || zoonEntity.getProperties() == null) {
            return null;
        }
        for (ZoonProperty property : zoonEntity.getProperties()) {
            if (isTitleCandidate(property)) {
                Object value = data.get(property.getPropertyName());
                if (value instanceof String text && !text.isBlank()) {
                    return text;
                }
            }
        }
        return null;
    }

    /**
     * @return true se l'entità ha almeno una proprietà da cui si possa ricavare un titolo.
     * Se non ne ha, {@link #resolveFromProperties} restituisce {@code null} perché non c'è nulla
     * da leggere, non perché l'utente abbia lasciato il titolo vuoto: i due casi vanno distinti.
     */
    public static boolean hasTitleProperty(ZoonEntity zoonEntity) {
        if (zoonEntity == null || zoonEntity.getProperties() == null) {
            return false;
        }
        return zoonEntity.getProperties().stream().anyMatch(ItemTitleResolver::isTitleCandidate);
    }

    private static boolean isTitleCandidate(ZoonProperty property) {
        return property != null
                && property.isSearchable()
                && ZoonProperty.ZoonPropertyType.STRING.equals(property.getType());
    }
}
