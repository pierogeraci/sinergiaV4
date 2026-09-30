package it.hndigee.zoonengine.application.service;

import it.hndigee.zoonengine.application.inputport.IdentityManagement;
import it.hndigee.zoonengine.domain.model.GroupModel;
import it.hndigee.zoonengine.domain.model.RoleModel;
import it.hndigee.zoonengine.domain.model.UserModel;
import it.hndigee.zoonengine.domain.model.ZoonProfileModel;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public class IdentityServiceTXFacade implements IdentityManagement {

    private final IdentityManagement identityService;

    public IdentityServiceTXFacade(IdentityManagement identityService) {
        this.identityService = identityService;
    }

    @Override
    public List<RoleModel> getRoleByGroupId(String groupId, String tenantId) {
        return identityService.getRoleByGroupId(groupId, tenantId);
    }

    @Override
    public List<RoleModel> getAllRoles(String tenantId) {
        return identityService.getAllRoles(tenantId);
    }

    @Override
    public List<ZoonProfileModel> getAllProfiles(String tenantId) {
        return identityService.getAllProfiles(tenantId);
    }

    @Override
    public List<RoleModel> getRoleByUserId(String userId, String tenantId) {
        return identityService.getRoleByUserId(userId, tenantId);
    }

    @Override
    public List<GroupModel> getAllGroups(String tenantId) {
        return identityService.getAllGroups(tenantId);
    }

    @Override
    public GroupModel getGroupByRoleId(String roleId, String tenantId) {
        return identityService.getGroupByRoleId(roleId, tenantId);
    }

    @Override
    public List<UserModel> getUserByRoleId(String roleId, String tenantId) {
        return identityService.getUserByRoleId(roleId, tenantId);
    }

    @Override
    public List<ZoonProfileModel> getProfileByUserId(String userId, String tenantId) {
        return identityService.getProfileByUserId(userId, tenantId);
    }

    @Override
    public List<ZoonProfileModel> getProfileByRoleId(String roleId, String tenantId) {
        return identityService.getProfileByRoleId(roleId, tenantId);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public RoleModel assignRoleToGroup(String groupId, RoleModel roleModel, String tenantId, String opUser, boolean testAssignRoleIdentity) throws Exception {
        return identityService.assignRoleToGroup(groupId, roleModel, tenantId, opUser, testAssignRoleIdentity);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public GroupModel removeRoleFromGroup(String groupId, String roleId, String tenantId, String opUser, boolean testAssignRoleIdentity) {
        return identityService.removeRoleFromGroup(groupId, roleId, tenantId, opUser, testAssignRoleIdentity);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public ZoonProfileModel assignUserToRole(ZoonProfileModel profile, String tenantId, String opUser, boolean testAssignUserIdentity) {
        return identityService.assignUserToRole(profile, tenantId, opUser, testAssignUserIdentity);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public RoleModel removeUserFromRole(String roleId, String userId, String tenantId, String opUser, boolean testRemoveUserIdentity) {
        return identityService.removeUserFromRole(roleId, userId, tenantId, opUser, testRemoveUserIdentity);
    }

    @Override
    public ZoonProfileModel updateProfile(ZoonProfileModel profile, String tenantId, String opUser) {
        return identityService.updateProfile(profile, tenantId, opUser);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public void deleteProfileById(String profileId, String tenantId, String opUser) {
        identityService.deleteProfileById(profileId, tenantId, opUser);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public void deleteGroupById(String groupId, String tenantId, String opUser, boolean testDeleteGroupIdentity) throws Exception {
        identityService.deleteGroupById(groupId, tenantId, opUser, testDeleteGroupIdentity);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public void deleteUserById(String userId, String tenantId, String opUser, boolean testDeleteUserIdentity) {
        identityService.deleteUserById(userId, tenantId, opUser, testDeleteUserIdentity);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public void deleteRoleById(String roleId, String tenantId, String opUser, boolean testDeleteRoleIdentity) {
        identityService.deleteRoleById(roleId, tenantId, opUser, testDeleteRoleIdentity);
    }

    @Override
    public RoleModel getRoleById(String roleId, String tenantId) {
        return identityService.getRoleById(roleId, tenantId);
    }

    @Override
    public GroupModel getGroupById(String groupId, String tenantId) {
        return identityService.getGroupById(groupId, tenantId);
    }
}
