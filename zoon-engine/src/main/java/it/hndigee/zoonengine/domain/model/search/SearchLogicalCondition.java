package it.hndigee.zoonengine.domain.model.search;

/**
 * Operatore logico per combinare i filtri di ricerca.
 */
public enum SearchLogicalCondition {
    AND,
    OR,
    /**
     * Gruppo di alternative: i filtri con questa condizione vengono combinati tra
     * loro in $or, e il gruppo risultante viene messo in $and con il resto della
     * query (es. ricerca generale su più campi + endDate == null). A differenza di
     * OR, non partecipa all'unione legacy AND-block ∪ OR-block.
     */
    OR_GROUPED
}
