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
     * @return il titolo già presente in {@code data}, altrimenti quello ricavato dalle proprietà
     * dell'entità, oppure {@code null} se non è possibile ricavarne uno.
     */
    public static String resolve(Map<String, Object> data, ZoonEntity zoonEntity) {
        if (data == null) {
            return null;
        }
        Object title = data.get(PROPERTY_TITLE);
        if (title instanceof String text && !text.isBlank()) {
            return text;
        }
        if (title != null && !(title instanceof String)) {
            // valore di tipo inatteso: non è un titolo e non va sovrascritto
            return null;
        }
        if (zoonEntity == null || zoonEntity.getProperties() == null) {
            return null;
        }
        for (ZoonProperty property : zoonEntity.getProperties()) {
            if (property.isSearchable() && ZoonProperty.ZoonPropertyType.STRING.equals(property.getType())) {
                Object value = data.get(property.getPropertyName());
                if (value instanceof String text && !text.isBlank()) {
                    return text;
                }
            }
        }
        return null;
    }
}
