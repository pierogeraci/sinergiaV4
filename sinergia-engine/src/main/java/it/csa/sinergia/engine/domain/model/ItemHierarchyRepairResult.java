package it.csa.sinergia.engine.domain.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Esito del job di riparazione delle catene {@code sinergiaAncestors} (Fase 5 del piano di
 * gerarchia a cartelle). {@code sinergiaParentId} è la fonte di verità: il job ricalcola
 * {@code sinergiaAncestors} da quello e conta quanti item erano già coerenti, quanti sono stati
 * corretti e quanti restano orfani (padre non risolvibile).
 */
public class ItemHierarchyRepairResult {

    private int inspected;
    private int repaired;
    private final List<String> orphanedItemIds = new ArrayList<>();

    public int getInspected() {
        return inspected;
    }

    public void incrementInspected() {
        this.inspected++;
    }

    public int getRepaired() {
        return repaired;
    }

    public void incrementRepaired() {
        this.repaired++;
    }

    public List<String> getOrphanedItemIds() {
        return orphanedItemIds;
    }

    public void addOrphan(String itemId) {
        this.orphanedItemIds.add(itemId);
    }
}
