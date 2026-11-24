package it.csa.sinergia.engine.domain.model.search;

/**
 * Visibility count additionally split by the value of one document field (for example the
 * folder parent): the field value never takes part in the authorization decision.
 */
public record GroupedItemVisibilityCount(Object groupValue, ItemVisibilityCount visibility) {
}
