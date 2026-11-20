package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Item;

import java.util.Map;

/**
 * Cancellazione built-in di un item comprensiva delle risorse tecniche collegate
 * (versioni dei file, asset embedded, note e allegati).
 *
 * <p>È il percorso usato dall'azione di tipo ELIMINA quando non è configurata alcuna regola:
 * la regola, quando c'è, resta interamente responsabile di cosa cancellare.</p>
 */
public interface ItemDeleteUseCase {

    /**
     * Cancella l'item e tutte le risorse tecniche collegate.
     *
     * @param item            item da cancellare (id, tenant e collection già valorizzati)
     * @param currentUserInfo contesto dell'utente corrente, usato per i controlli autorizzativi
     * @return                true se l'item è stato cancellato
     */
    boolean deleteItemWithLinkedResources(Item item, Map<String, Object> currentUserInfo);

    /**
     * Cancellazione amministrativa usata quando l'intera entità viene rimossa: nessun controllo di
     * ammissibilità legato all'utente (permesso "removable" sul padre, contenitore non vuoto), perché
     * il tipo stesso sta scomparendo. Cancella logicamente l'item e ripulisce note, allegati e file.
     *
     * @return true se l'item è stato cancellato
     * @throws it.csa.sinergia.engine.domain.exception.TechnicalException se la pulizia delle risorse collegate è parziale
     */
    boolean deleteItemForEntityRemoval(org.bson.types.ObjectId itemId, String tenantId, String collectionName, String username);
}
