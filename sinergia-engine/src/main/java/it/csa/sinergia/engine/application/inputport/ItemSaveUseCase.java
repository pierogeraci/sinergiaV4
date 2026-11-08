package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;

/**
 * Persistenza "built-in" di un item, cioè la sequenza di passi che l'azione SALVA esegue
 * da sempre lato server.
 *
 * <p>La logica vive qui — e non dentro {@code ActionService} — perché deve poter essere
 * riusata identica da due chiamanti:</p>
 * <ul>
 *     <li>l'azione SALVA, quando l'entità non ha una regola di creazione/salvataggio configurata;</li>
 *     <li>una regola di creazione/salvataggio, che sostituisce la persistenza built-in ma non deve
 *         essere costretta a riscriverne i passi (merge dei soli campi editabili, conferma degli
 *         asset in sospeso, allineamento degli identificativi). La regola la invoca tramite
 *         {@code sinergiaSDK.saveItem(item)}.</li>
 * </ul>
 *
 * <p>Se questi passi restassero duplicati nei due percorsi, una regola sostitutiva perderebbe
 * silenziosamente lo stato di workflow dell'item e gli allegati caricati nella stessa sessione.</p>
 */
public interface ItemSaveUseCase {

    /**
     * Salva l'item risolvendo la definizione corrente della sua entità dal nome.
     *
     * <p>La risoluzione è fail-closed: se l'entità non è risolvibile la scrittura non avviene.</p>
     *
     * @param item item da salvare (nuovo se {@code item.getId() == null}, altrimenti aggiornamento)
     * @return item come risulta dopo la scrittura, con {@code itemId} e {@code jcrUUID} valorizzati
     */
    Item save(Item item);

    /**
     * Salva l'item usando una definizione di entità già risolta dal chiamante.
     *
     * @param sinergiaEntity definizione corrente dell'entità dell'item
     * @param item       item da salvare
     * @return item come risulta dopo la scrittura, con {@code itemId} e {@code jcrUUID} valorizzati
     */
    Item save(SinergiaEntity sinergiaEntity, Item item);
}
