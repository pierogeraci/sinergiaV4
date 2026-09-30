package it.hndigee.zoonengine.infrastructure.rest.data.response.wsimpl;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.search.SearchCriteria;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RelatedItem {

    private String entityName;
    private Multilingual entityLabelMultilingual;
    private String color;
    private List<LinkedHashMap<String, Object>> itemList = new ArrayList<>();
    private SearchCriteria filters = new SearchCriteria();

}
