package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.domain.service.BaseSinergiaModel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RoleModel extends BaseSinergiaModel {
    private String id;
    private String keycloakId;
    private String name;
    private String label;
    private Boolean enabled;
    private Boolean searchable;
    private String associatedGroupId;
    private String associatedGroupName;
    private String applicationRoleKey;
    private String applicationRoleName;
    private List<UserModel> users = new ArrayList<>(0);
}
