package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;

import java.util.List;


public interface GroupManagementInterface {

    GroupModel getGroupById(String groupId, String tenantId);

    GroupModel getGroupByName(String groupName, String tenantId);

    List<GroupModel> getAllGroups(String tenantId);

    GroupModel createGroup(GroupModel group, String tenantId, String username, boolean testCreate) throws Exception;

    GroupModel updateGroup(String groupId, GroupModel group, String tenantId, String username, boolean testUpdate);

    void deleteGroup(String groupId, String tenantId, String username, boolean testDelete) throws Exception;

    List<GroupModel> getRootGroups(String tenantId);

    GroupModel getRootGroupById(String groupId, String tenantId);

    GroupModel removeRole(GroupModel groupModel, RoleModel role, String tenantId, String username, boolean testRemoveRole);

    GroupModel assignRoleToGroup(String groupId, RoleModel roleModel, String tenantId, String username, boolean testAssignRole) throws Exception;

}

