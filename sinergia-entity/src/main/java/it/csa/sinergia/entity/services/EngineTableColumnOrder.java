package it.csa.sinergia.entity.services;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ordine delle colonne di tabella scelto in Admin ({@code tableColumnOrder} del payload di sync).
 *
 * <p>Si applica solo all'ordine della configurazione di tabella: l'ordine del componente, che
 * governa anche filtri, form e dettaglio Cartelle, resta quello naturale del payload. Le colonne
 * elencate vengono prima, nell'ordine scelto; le altre (non elencate, figli delle strutture,
 * colonne solo-lookup) seguono nell'ordine naturale. Il motore normalizza già la lista: qui i
 * nomi sconosciuti sono semplicemente ignorati. Chiave assente o lista vuota = ordine naturale.</p>
 */
final class EngineTableColumnOrder {

    private final Map<String, Integer> ranks;

    private EngineTableColumnOrder(Map<String, Integer> ranks) {
        this.ranks = ranks;
    }

    static EngineTableColumnOrder from(Map<String, Object> objectDTO) {
        Object raw = objectDTO == null ? null : objectDTO.get("tableColumnOrder");
        if (!(raw instanceof List<?>)) {
            return new EngineTableColumnOrder(Collections.emptyMap());
        }
        Map<String, Integer> ranks = new HashMap<>();
        for (Object item : (List<?>) raw) {
            if (item instanceof String && !((String) item).isBlank()) {
                ranks.putIfAbsent(((String) item).trim(), ranks.size());
            }
        }
        return new EngineTableColumnOrder(ranks);
    }

    /**
     * Ordine della configurazione di tabella. Le colonne elencate occupano 1..n; le altre
     * conservano l'ordine naturale spostato oltre n, così restano dopo tutte quelle elencate.
     */
    long tableOrder(String name, boolean topLevel, long naturalOrder) {
        Integer rank = topLevel && name != null ? ranks.get(name) : null;
        return rank != null ? rank + 1L : naturalOrder + ranks.size();
    }
}
