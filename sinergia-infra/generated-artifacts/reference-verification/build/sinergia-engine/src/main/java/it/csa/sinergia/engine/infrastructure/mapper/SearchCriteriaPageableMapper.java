package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchSortDirection;
import it.csa.sinergia.engine.domain.model.search.SearchSortOrder;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
public class SearchCriteriaPageableMapper implements DomainObj2OutputObjMapper<SearchCriteria, Pageable> {

    @Override
    public Pageable domainObj2OutputObject(SearchCriteria searchCriteria) {

        int pageNumber = searchCriteria.getPageNumber();
        int pageSize = searchCriteria.getPageSize();
        if (pageNumber < 0) pageNumber = 0;
        if (pageSize <= 0) pageSize = 10;

        Sort sort = Sort.unsorted();
        SearchSortOrder sortOrder = searchCriteria.getSortOrder();

        if (sortOrder != null) {
            if (sortOrder.getDirection() == SearchSortDirection.ASC) {
                sort = Sort.by(Sort.Order.asc(sortOrder.getFieldName()));
            } else if (sortOrder.getDirection() == SearchSortDirection.DESC) {
                sort = Sort.by(Sort.Order.desc(sortOrder.getFieldName()));
            }
        }

        return PageRequest.of(pageNumber, pageSize, sort);
    }

    @Override
    public SearchCriteria outputObj2DomainObj(Pageable entity) {
        // not used
        return new SearchCriteria();
    }
}
