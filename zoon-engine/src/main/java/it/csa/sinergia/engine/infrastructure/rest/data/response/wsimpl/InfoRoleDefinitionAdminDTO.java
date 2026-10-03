package it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InfoRoleDefinitionAdminDTO {
    private String roleDefinitionAdminId;
    private String name;
    private LinkedHashMap<String, String> descriptionMultilingual;
}
