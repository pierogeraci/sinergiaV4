package it.csa.sinergia.engine.infrastructure.rest.data.request.search;

import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchSortOrder;
import it.csa.sinergia.engine.domain.model.search.SearchType;
import lombok.Data;

import java.util.List;

@Data
public class SearchCriteriaDTO {
    private com.fasterxml.jackson.databind.JsonNode lookupContext;
    private List<SearchFilter> filters;
    private int pageNumber;
    private int pageSize;
    private SearchSortOrder sortOrder;
    private List<String> entityList;
    private SearchType searchType;
    private boolean countOnly;
    /** Which list a count-only request refers to; absent means the Home recent-items list. */
    private CountScope countScope;

    public enum CountScope {
        /** "Modificati di recente da me": strict user/date scope required. */
        RECENT,
        /** Global search results: the caller's search filters, without the Home scope. */
        SEARCH
    }
}
