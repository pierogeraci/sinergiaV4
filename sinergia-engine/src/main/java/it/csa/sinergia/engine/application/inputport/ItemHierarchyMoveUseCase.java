package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.ItemHierarchyRepairResult;

import java.util.Map;

/**
 * Spostamento di un item nella gerarchia a cartelle (Fase 5 del piano) e riparazione delle
 * catene {@code sinergiaAncestors} corrotte.
 *
 * <p>Lo spostamento cambia {@code sinergiaParentId} di un nodo e riallinea {@code sinergiaAncestors} di
 * tutto il suo sottoalbero. {@code sinergiaParentId} resta sempre la fonte di verità:
 * {@code sinergiaAncestors} sui discendenti è un valore derivato che il job di riparazione può
 * sempre ricostruire da zero se un aggiornamento parziale lo lascia incoerente.</p>
 */
public interface ItemHierarchyMoveUseCase {

    /**
     * Sposta l'item {@code itemId} sotto {@code newParentId} (o alla radice se {@code null}),
     * propagando il nuovo prefisso di ancestor a tutto il sottoalbero.
     *
     * <p>Fail-closed: item sorgente non risolvibile, nuovo padre non risolvibile, tipo non
     * ammesso fra i {@code contents byReference} del nuovo padre, ciclo (padre coincidente col
     * nodo o con un suo discendente) o profondità massima superata da un discendente qualunque
     * bloccano l'intera operazione prima di scrivere qualunque documento.</p>
     *
     * @param itemId           id dell'item da spostare
     * @param newParentId      id del nuovo padre, {@code null} per spostare alla radice
     * @param tenantId         tenant corrente
     * @param currentUserInfo  utente corrente, per {@code modificationUser}
     * @return l'item spostato, con {@code sinergiaParentId}/{@code sinergiaAncestors} aggiornati
     */
    Item moveItem(String itemId, String newParentId, String tenantId, Map<String, Object> currentUserInfo);

    /**
     * Ricalcola {@code sinergiaAncestors} di ogni item applicativo non di sistema a partire dalla
     * catena di {@code sinergiaParentId}, ignorando il valore preesistente di {@code sinergiaAncestors}.
     * Idempotente: eseguirlo su catene già coerenti non cambia nulla.
     *
     * <p>Un item il cui {@code sinergiaParentId} non risolve più (padre cancellato/irraggiungibile)
     * viene segnalato come orfano invece di essere riattaccato silenziosamente alla radice — la
     * bonifica degli orfani è compito della Fase 6.</p>
     *
     * @param tenantId tenant su cui eseguire la riparazione
     * @return conteggio di item ispezionati, riparati e segnalati come orfani
     */
    ItemHierarchyRepairResult repairHierarchyChains(String tenantId);

    /**
     * Cancellazione (Fase 6 del piano). Senza {@code cascade}, blocca la cancellazione se
     * {@code itemId} ha almeno un figlio diretto (stesso controllo, senza filtro ACE, usato dalle
     * cancellazioni generiche in {@code SinergiaSDKUseCase}): nessuna cancellazione può nascondere
     * contenuto. Con {@code cascade=true}, cancella logicamente l'intero sottoalbero (selezionato
     * in un colpo solo via {@code sinergiaAncestors}) e infine il nodo stesso.
     *
     * @param itemId          id dell'item da cancellare
     * @param cascade         se {@code true}, cancella anche l'intero sottoalbero
     * @param tenantId        tenant corrente
     * @param currentUserInfo utente corrente, per l'audit della cancellazione logica
     * @return numero di item cancellati (1 se non cascade, 1 + discendenti se cascade)
     */
    int deleteItemHierarchy(String itemId, boolean cascade, String tenantId, Map<String, Object> currentUserInfo);

    /**
     * Collega un item non cartella a una cartella aggiuntiva (il padre principale non cambia).
     * Tutti i controlli avvengono prima della scrittura, che è un solo {@code $addToSet}.
     * Idempotente. Il collegamento non concede accesso.
     *
     * @return l'item aggiornato
     */
    Item linkItemToFolder(String itemId, String folderId, String tenantId, Map<String, Object> currentUserInfo);

    /** Rimuove il collegamento di un item a una cartella aggiuntiva. Idempotente. */
    Item unlinkItemFromFolder(String itemId, String folderId, String tenantId, Map<String, Object> currentUserInfo);

    /**
     * Toglie da tutti gli item i collegamenti verso le cartelle indicate, già cancellate.
     * Senza filtro di accesso; id che non sono cartelle non hanno effetto.
     *
     * @return numero di item da cui è stato tolto almeno un collegamento
     */
    long removeLinksToDeletedFolders(java.util.Collection<org.bson.types.ObjectId> folderIds, String tenantId);

    /** Riferimento a un item di un sottoalbero: id, collection di appartenenza e profondità (lunghezza della catena antenati). */
    record DescendantRef(org.bson.types.ObjectId id, String collectionName, int depth) {
    }

    /**
     * Discendenti di {@code itemId} su tutte le collection delle entità applicative, senza filtro ACE.
     * Non modifica nulla.
     */
    java.util.List<DescendantRef> findDescendants(org.bson.types.ObjectId itemId, String tenantId);
}
