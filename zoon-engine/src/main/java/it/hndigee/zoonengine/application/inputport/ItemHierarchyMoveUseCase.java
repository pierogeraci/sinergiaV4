package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.model.ItemHierarchyRepairResult;

import java.util.Map;

/**
 * Spostamento di un item nella gerarchia a cartelle (Fase 5 del piano) e riparazione delle
 * catene {@code zoonAncestors} corrotte.
 *
 * <p>Lo spostamento cambia {@code zoonParentId} di un nodo e riallinea {@code zoonAncestors} di
 * tutto il suo sottoalbero. {@code zoonParentId} resta sempre la fonte di verità:
 * {@code zoonAncestors} sui discendenti è un valore derivato che il job di riparazione può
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
     * @return l'item spostato, con {@code zoonParentId}/{@code zoonAncestors} aggiornati
     */
    Item moveItem(String itemId, String newParentId, String tenantId, Map<String, Object> currentUserInfo);

    /**
     * Ricalcola {@code zoonAncestors} di ogni item applicativo non di sistema a partire dalla
     * catena di {@code zoonParentId}, ignorando il valore preesistente di {@code zoonAncestors}.
     * Idempotente: eseguirlo su catene già coerenti non cambia nulla.
     *
     * <p>Un item il cui {@code zoonParentId} non risolve più (padre cancellato/irraggiungibile)
     * viene segnalato come orfano invece di essere riattaccato silenziosamente alla radice — la
     * bonifica degli orfani è compito della Fase 6.</p>
     *
     * @param tenantId tenant su cui eseguire la riparazione
     * @return conteggio di item ispezionati, riparati e segnalati come orfani
     */
    ItemHierarchyRepairResult repairHierarchyChains(String tenantId);
}
