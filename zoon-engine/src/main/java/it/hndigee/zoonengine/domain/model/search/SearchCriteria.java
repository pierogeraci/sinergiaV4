package it.hndigee.zoonengine.domain.model.search;

import it.hndigee.zoonengine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@NoArgsConstructor
public class SearchCriteria {

    private List<SearchFilter> filters;
    private int pageNumber;
    private int pageSize;
    private SearchSortOrder sortOrder;

    public SearchCriteria(SearchCriteriaDTO searchCriteriaDTO) {
        this.filters = searchCriteriaDTO.getFilters();
        this.pageNumber = searchCriteriaDTO.getPageNumber();
        this.pageSize = searchCriteriaDTO.getPageSize();
        this.sortOrder = searchCriteriaDTO.getSortOrder();
    }

    public SearchCriteria clone() throws CloneNotSupportedException {
        return (SearchCriteria) super.clone();
    }

}
