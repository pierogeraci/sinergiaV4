package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;

import java.util.List;

public interface IdentityManagement {

    List<RoleModel> getRoleByGroupId(String groupId, String tenantId);

    List<RoleModel> getAllRoles(String tenantId);

    List<SinergiaProfileModel> getAllProfiles(String tenantId);

    List<RoleModel> getRoleByUserId(String userId, String tenantId);

    List<GroupModel> getAllGroups(String tenantId);

    GroupModel getGroupByRoleId(String roleId, String tenantId);

    List<UserModel> getUserByRoleId(String roleId, String tenantId);

    List<SinergiaProfileModel> getProfileByUserId(String userId, String tenantId);

    List<SinergiaProfileModel> getProfileByRoleId(String roleId, String tenantId);

    RoleModel assignRoleToGroup(String groupId, RoleModel roleModel, String tenantId, String opUser, boolean testAssignRoleIdentity) throws Exception;

    GroupModel removeRoleFromGroup(String groupId, String roleId, String tenantId, String opUser, boolean testAssignRoleIdentity);

    SinergiaProfileModel assignUserToRole(SinergiaProfileModel profile, String tenantId, String opUser, boolean testAssignUserIdentity);

    RoleModel removeUserFromRole(String roleId, String userId, String tenantId, String opUser, boolean testRemoveUserIdentity);

    SinergiaProfileModel updateProfile(SinergiaProfileModel profile, String tenantId, String opUser);

    void deleteProfileById(String profileId, String tenantId, String opUser);

    void deleteGroupById(String groupId, String tenantId, String opUser, boolean testDeleteGroupIdentity) throws Exception;

    void deleteUserById(String userId, String tenantId, String opUser, boolean testDeleteUserIdentity);

    void deleteRoleById(String roleId, String tenantId, String opUser, boolean testDeleteRoleIdentity);

    RoleModel getRoleById(String roleId, String tenantId);

    GroupModel getGroupById(String groupId, String tenantId);
}
