package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.RoleModel;
import it.hndigee.zoonengine.domain.model.UserModel;

import java.util.List;


public interface RoleManagementInterface {
    RoleModel getRoleById(String roleId, String tenantId);

    List<RoleModel> getAllRoles(String tenantId);

    List<RoleModel> getRolesByGroup(String groupId, String tenantId);

    RoleModel createRole(RoleModel role, String tenantId, String username, boolean testCreate);

    RoleModel updateRole(String roleId, RoleModel role, String tenantId, String username) throws Exception;

    void deleteRole(String roleId, String tenantId, String username, boolean testDelete);

    RoleModel getRoleByName(String roleName, String tenantId);

    RoleModel addUserToRole(String roleId, UserModel user, String tenantId, String username);

    RoleModel removeUserFromRole(String roleId, UserModel user, String tenantId, String username);
}
