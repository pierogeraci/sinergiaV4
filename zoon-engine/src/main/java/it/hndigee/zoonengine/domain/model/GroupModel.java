package it.hndigee.zoonengine.domain.model;

import it.hndigee.zoonengine.domain.service.BaseZoonModel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GroupModel extends BaseZoonModel {

    private String id;
    private String containerGroup;
    private String keycloakId;
    private String label;
    private String name;
    private boolean enabled;
    private boolean searchable;
    private List<GroupModel> childrenGroups;
    private String parentId;
    private String tenantId;
    private List<RoleModel> childrenRoles;
    private Set<String> flatChildrenSet = new HashSet<>(0);
}
