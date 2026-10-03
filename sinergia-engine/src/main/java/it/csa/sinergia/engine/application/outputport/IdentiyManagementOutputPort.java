package it.csa.sinergia.engine.application.outputport;

import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;

import java.util.List;
import java.util.Optional;

public interface IdentiyManagementOutputPort {
    // --- USERS ---
    Optional<UserModel> getUserById(String userId, String realm);
    List<UserModel> getAllUsers(String realm);
    Optional<UserModel> createUser(UserModel user, String realm) throws BusinessRuleViolationException;
    UserModel updateUser(String userId, UserModel user, String realm);
    boolean deleteUser(String userId, String realm);
    Optional<UserModel> createUserWithTempPassword(UserModel userModel, String tenantId, String temporaryPassword, boolean temporary);
    void resetUserPasswordTemporary(String realm, String keycloakUserId, String tempPassword);
    void logoutUserSessions(String realm, String keycloakUserId);


    // --- GROUPS ---
    Optional<GroupModel> getGroupById(String groupId, String realm);
    Optional<GroupModel> getGroupByName(String groupName, String realm) throws Exception;
    List<GroupModel> getAllGroups(String realm) throws Exception;
    Optional<GroupModel> createGroup(GroupModel group, String realm, String keycloakParentId);
    GroupModel updateGroup(String groupId, GroupModel group, String realm, String keycloakParentId);
    void deleteGroup(String groupId, String realm) throws Exception;
    List<GroupModel> getGroupsByUser(String userId, String realm) throws Exception;
    void addUserToGroup(String userId, String groupId, String realm) throws Exception;
    void removeUserFromGroup(String userId, String groupId, String realm) throws Exception;
    List<GroupModel> getAllRootGroups(String realm) throws Exception;
    List<GroupModel> getRootGroupsByUser(String userId, String realm) throws Exception;

    // --- ROLES ---
    Optional<RoleModel> getRoleByName(String roleName, String realm);
    List<RoleModel> getAllRoles(String realm) throws Exception;
    List<RoleModel> getRolesByGroup(String groupId, String realm) throws Exception;
    Optional<RoleModel> createRole(RoleModel role, String realm);
    Optional<RoleModel> updateRole(String roleId, RoleModel role, String realm);
    void deleteRole(String roleId, String realm);
    void assignRoleToGroup(String groupId, String roleName, String realm) throws Exception;
    void removeRoleFromGroup(String groupId, String roleName, String realm);


}
