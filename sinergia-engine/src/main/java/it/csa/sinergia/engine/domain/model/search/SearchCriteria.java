package it.csa.sinergia.engine.domain.model.search;

import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@NoArgsConstructor
public class SearchCriteria {

    private List<SearchFilter> filters;
    private List<LookupFilterExpression> lookupRestrictions = List.of();
    private int pageNumber;
    private int pageSize;
    private SearchSortOrder sortOrder;
    private boolean countResults = true;

    public SearchCriteria(SearchCriteriaDTO searchCriteriaDTO) {
        this.filters = searchCriteriaDTO.getFilters();
        this.pageNumber = searchCriteriaDTO.getPageNumber();
        this.pageSize = searchCriteriaDTO.getPageSize();
        this.sortOrder = searchCriteriaDTO.getSortOrder();
    }

    public SearchCriteria clone() {
        // super.clone() would throw CloneNotSupportedException (class is not Cloneable);
        // build a copy manually, with a new mutable filters list so that per-entity
        // additions (e.g. general-search filters) don't leak into the shared criteria.
        SearchCriteria copy = new SearchCriteria();
        copy.setFilters(this.filters != null ? new java.util.ArrayList<>(this.filters) : new java.util.ArrayList<>());
        copy.setPageNumber(this.pageNumber);
        copy.setPageSize(this.pageSize);
        copy.setSortOrder(this.sortOrder);
        copy.setLookupRestrictions(this.lookupRestrictions);
        copy.setCountResults(this.countResults);
        return copy;
    }

}
