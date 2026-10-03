package it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InfoRoleDTO {
    private String roleId;
    private String name;
    private Object descriptionMultilingual;
    private String roleDefinitionId;
    private String groupId;
    private List<String> profileIdList;
}
