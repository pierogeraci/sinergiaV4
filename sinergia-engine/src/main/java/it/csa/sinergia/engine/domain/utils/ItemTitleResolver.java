package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;

import java.util.Map;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_TITLE;

/**
 * Risolve il titolo di un item dalle proprietà dell'entità.
 *
 * <p>Il titolo generico dell'item ({@code data.title}) non ha un campo dedicato nella form:
 * è la prima proprietà stringa ricercabile non vuota dell'entità, tipicamente {@code titolo}.
 * Il salvataggio lo ricalcola e lo persiste ad ogni scrittura, così che ordinamento e ricerca
 * per titolo lavorino su un campo realmente valorizzato.</p>
 *
 * <p>La logica sta qui, e non duplicata nei singoli servizi, perché scrittura, lettura e
 * validazione devono mostrare all'utente lo stesso titolo: se divergessero, una regola potrebbe
 * rifiutare un titolo diverso da quello che l'utente vede in elenco.</p>
 */
public final class ItemTitleResolver {

    private ItemTitleResolver() {
    }

    /**
     * Titolo da mostrare in lettura.
     *
     * <p>Se l'entità ha una regola del titolo, il titolo salvato è quello prodotto dalla regola e
     * vince: qui la regola non è eseguibile e ricavarlo dalle proprietà mostrerebbe in elenco un
     * titolo diverso da quello persistito, su cui invece lavorano ordinamento e ricerca.</p>
     *
     * <p>Negli altri casi vincono le proprietà: sugli item scritti da percorsi che non calcolano il
     * titolo, il valore in {@code data.title} può essere il residuo di un salvataggio precedente e
     * non riflettere quello che l'utente ha appena scritto nel form.</p>
     *
     * @return il titolo ricavato dalle proprietà dell'entità, altrimenti quello eventualmente
     * presente in {@code data}, oppure {@code null} se non è possibile ricavarne uno.
     */
    public static String resolve(Map<String, Object> data, SinergiaEntity sinergiaEntity) {
        if (data == null) {
            return null;
        }
        Object title = data.get(PROPERTY_TITLE);
        String storedTitle = title instanceof String text && !text.isBlank() ? text : null;
        if (storedTitle != null && sinergiaEntity != null && sinergiaEntity.getTitleRuleId() != null) {
            return storedTitle;
        }
        String titleFromProperties = resolveFromProperties(data, sinergiaEntity);
        return titleFromProperties != null ? titleFromProperties : storedTitle;
    }

    /**
     * Ricava il titolo dalla prima proprietà stringa ricercabile non vuota dell'entità,
     * ignorando il valore eventualmente presente in {@code data.title}.
     *
     * <p>È la variante da usare in scrittura: il titolo persistito è una copia derivata e va
     * ricalcolato ad ogni salvataggio, altrimenti al primo rename resterebbe quello vecchio
     * (il client rimanda indietro il titolo che ha ricevuto in lettura).</p>
     *
     * @return il titolo ricavato dalle proprietà, oppure {@code null} se nessuna è valorizzata.
     */
    public static String resolveFromProperties(Map<String, Object> data, SinergiaEntity sinergiaEntity) {
        if (data == null || sinergiaEntity == null || sinergiaEntity.getProperties() == null) {
            return null;
        }
        for (SinergiaProperty property : sinergiaEntity.getProperties()) {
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
    public static boolean hasTitleProperty(SinergiaEntity sinergiaEntity) {
        if (sinergiaEntity == null || sinergiaEntity.getProperties() == null) {
            return false;
        }
        return sinergiaEntity.getProperties().stream().anyMatch(ItemTitleResolver::isTitleCandidate);
    }

    private static boolean isTitleCandidate(SinergiaProperty property) {
        return property != null
                && property.isSearchable()
                && SinergiaProperty.ZoonPropertyType.STRING.equals(property.getType());
    }
}
