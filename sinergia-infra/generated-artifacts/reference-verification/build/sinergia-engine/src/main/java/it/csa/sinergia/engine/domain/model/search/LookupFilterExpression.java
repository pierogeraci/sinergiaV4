package it.csa.sinergia.engine.domain.model.search;

import java.util.List;

/** Immutable, typed boolean expression, separate from legacy search AND/OR union. */
public record LookupFilterExpression(SearchFilter filter, boolean or, List<LookupFilterExpression> children) {
    public static LookupFilterExpression leaf(SearchFilter filter) {
        return new LookupFilterExpression(filter, false, List.of());
    }

    public static LookupFilterExpression group(boolean or, List<LookupFilterExpression> children) {
        return new LookupFilterExpression(null, or, List.copyOf(children));
    }
}
