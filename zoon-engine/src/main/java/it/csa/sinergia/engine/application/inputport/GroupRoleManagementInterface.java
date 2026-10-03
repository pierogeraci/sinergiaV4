package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;

import java.util.List;


public interface GroupRoleManagementInterface {


    List<RoleModel> getRolesOfGroup(String groupId, String tenantId);

    GroupModel assignRoleToGroup(String groupId, RoleModel roleId, String tenantId, String username) throws Exception;

    GroupModel unassignRoleToGroup(String groupId, String roleId, String tenantId, String username) throws Exception;

}

