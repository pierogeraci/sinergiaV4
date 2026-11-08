package it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl;

import it.csa.sinergia.engine.domain.model.Multilingual;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InfoGroupDTO {
    private String groupId;
    private String name;
    private Multilingual descriptionMultilingual;
    private List<String> roleIdList;
    private String parentGroupId;
    private List<String> childrenGroupIdList;
}
