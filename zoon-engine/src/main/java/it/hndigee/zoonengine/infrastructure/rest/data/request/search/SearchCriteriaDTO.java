package it.hndigee.zoonengine.infrastructure.rest.data.request.search;

import it.hndigee.zoonengine.domain.model.search.SearchFilter;
import it.hndigee.zoonengine.domain.model.search.SearchSortOrder;
import it.hndigee.zoonengine.domain.model.search.SearchType;
import lombok.Data;

import java.util.List;

@Data
public class SearchCriteriaDTO {
    private List<SearchFilter> filters;
    private int pageNumber;
    private int pageSize;
    private SearchSortOrder sortOrder;
    private List<String> entityList;
    private SearchType searchType;
}
