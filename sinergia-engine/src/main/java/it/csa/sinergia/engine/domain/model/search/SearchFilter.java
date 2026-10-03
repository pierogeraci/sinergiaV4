package it.csa.sinergia.engine.domain.model.search;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.AND;
import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.OR;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.EQ;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SearchFilter {

    private String fieldName;
    private SearchOperationType operationType;
    private SearchLogicalCondition logicalCondition;
    private Object value;

    public static SearchFilter searchFilterMyItems(String profileId) {
        SearchFilter searchFilterMyItems = new SearchFilter();
        searchFilterMyItems.setFieldName(ASSIGNEE);
        searchFilterMyItems.setOperationType(EQ);
        searchFilterMyItems.setLogicalCondition(AND);
        searchFilterMyItems.setValue(profileId);
        return searchFilterMyItems;
    }

    public static SearchFilter searchFilterOtherItems(java.util.List<String> profileIds) {
        SearchFilter searchFilterOtherItems = new SearchFilter();
        searchFilterOtherItems.setFieldName(ASSIGNEE);
        // IN in AND: vincolo obbligatorio (assignee ∈ team) che si combina con gli altri
        // filtri, invece di N filtri OR che col mapper legacy diventerebbero alternative
        // agli altri vincoli della query.
        searchFilterOtherItems.setOperationType(SearchOperationType.IN);
        searchFilterOtherItems.setLogicalCondition(AND);
        searchFilterOtherItems.setValue(profileIds);
        return searchFilterOtherItems;
    }

    public static SearchFilter searchFilterFavorites(String profileId) {
        SearchFilter searchFilterFavorites = new SearchFilter();
        // I preferiti sono per-profilo: data.favorite è la lista dei riferimenti deboli ai
        // profili che hanno messo l'item tra i preferiti, quindi il confronto va fatto
        // sull'itemId del riferimento (Mongo attraversa l'array da solo), non sul campo
        // radice — che sui documenti legacy vale ancora la stringa "0".
        searchFilterFavorites.setFieldName(DATA + PROPERTY_FAVORITE + "." + PROPERTY_ITEM_ID);
        searchFilterFavorites.setOperationType(EQ);
        searchFilterFavorites.setLogicalCondition(AND);
        searchFilterFavorites.setValue(profileId);
        return searchFilterFavorites;
    }

    public static List<SearchFilter> searchFilterSinergiaGeneralSearch(List<String> fieldNameList, Object value) {
        return fieldNameList.stream()
                .map(propertyName -> {
                    SearchFilter filter = new SearchFilter();
                    filter.setFieldName(propertyName);
                    filter.setOperationType(SearchOperationType.CONTAINS);
                    filter.setLogicalCondition(SearchLogicalCondition.OR_GROUPED);
                    filter.setValue(value);
                    return filter;
                })
                .toList();
    }

}
