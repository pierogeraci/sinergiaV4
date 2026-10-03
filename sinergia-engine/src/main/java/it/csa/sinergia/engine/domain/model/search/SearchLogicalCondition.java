package it.csa.sinergia.engine.domain.model.search;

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
    OR_GROUPED,
    /**
     * Vincolo obbligatorio: il filtro viene messo in $and con tutto il resto della query,
     * senza partecipare né all'unione legacy AND-block ∪ OR-block né al gruppo OR_GROUPED.
     * Serve ai filtri che restringono l'ambito della ricerca e non possono essere aggirati
     * da un ramo OR del chiamante (es. il contenuto di una cartella nella gerarchia).
     */
    AND_MANDATORY
}
