package it.csa.sinergia.engine.domain.model.search;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class SearchSortOrder {
    private String fieldName;
    private SearchSortDirection direction;

}
