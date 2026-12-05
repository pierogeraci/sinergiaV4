package it.csa.sinergia.engine.domain.model.search;

public enum SearchOperationType {
    EQ,   // Equal (==)
    GT,   // Greater Than (>)
    GTE,  // Greater Than or Equal (>=)
    LT,   // Less Than (<)
    LTE,   // Less Than or Equal (<=)
    NE,
    IN,
    NIN,
    CONTAINS,
    SCALAR_CONTAINS,
    DATE_CONTAINS
}
