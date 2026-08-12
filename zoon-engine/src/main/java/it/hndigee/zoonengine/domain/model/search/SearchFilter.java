package it.hndigee.zoonengine.domain.model.search;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

import static it.hndigee.zoonengine.domain.model.search.SearchLogicalCondition.AND;
import static it.hndigee.zoonengine.domain.model.search.SearchLogicalCondition.OR;
import static it.hndigee.zoonengine.domain.model.search.SearchOperationType.EQ;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.*;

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

    public static SearchFilter searchFilterOtherItems(String profileId) {
        SearchFilter searchFilterMyItems = new SearchFilter();
        searchFilterMyItems.setFieldName(ASSIGNEE);
        searchFilterMyItems.setOperationType(EQ);
        searchFilterMyItems.setLogicalCondition(OR);
        searchFilterMyItems.setValue(profileId);
        return searchFilterMyItems;
    }

    public static SearchFilter searchFilterFavorites(String profileId) {
        SearchFilter searchFilterFavorites = new SearchFilter();
        searchFilterFavorites.setFieldName(DATA + PROPERTY_FAVORITE);
        searchFilterFavorites.setOperationType(EQ);
        searchFilterFavorites.setLogicalCondition(AND);
        searchFilterFavorites.setValue(profileId);
        return searchFilterFavorites;
    }

    public static List<SearchFilter> searchFilterZoonGeneralSearch(List<String> fieldNameList, Object value) {
        return fieldNameList.stream()
                .map(propertyName -> {
                    SearchFilter filter = new SearchFilter();
                    filter.setFieldName(propertyName);
                    filter.setOperationType(EQ);
                    filter.setLogicalCondition(OR);
                    filter.setValue(value);
                    return filter;
                })
                .toList();
    }

}
