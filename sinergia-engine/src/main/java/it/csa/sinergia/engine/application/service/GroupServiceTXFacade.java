package it.csa.sinergia.engine.application.service;

import it.csa.sinergia.engine.application.inputport.GroupManagementInterface;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.service.GroupService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
public class GroupServiceTXFacade implements GroupManagementInterface {

    private final GroupService groupService;

    public GroupServiceTXFacade(GroupService groupService) {
        this.groupService = groupService;
    }

    @Override
    public GroupModel getGroupById(String groupId, String tenantId) {
        return groupService.getGroupById(groupId, tenantId);
    }

    @Override
    public GroupModel getGroupByName(String groupName, String tenantId) {
        return groupService.getGroupByName(groupName, tenantId);
    }

    @Override
    public List<GroupModel> getAllGroups(String tenantId) {
        return groupService.getAllGroups(tenantId);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public GroupModel createGroup(GroupModel group, String tenantId, String username, boolean testCreate) throws Exception {
        return groupService.createGroup(group, tenantId, username, testCreate);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public GroupModel updateGroup(String groupId, GroupModel group, String tenantId, String username, boolean testCreate) {
        return groupService.updateGroup(groupId, group, tenantId, username, testCreate);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public void deleteGroup(String groupId, String tenantId, String username, boolean testCreate) throws Exception {
        groupService.deleteGroup(groupId, tenantId, username, testCreate);
    }

    @Override
    public List<GroupModel> getRootGroups(String tenantId) {
        return groupService.getRootGroups(tenantId);
    }

    @Override
    public GroupModel getRootGroupById(String groupId, String tenantId) {
        return groupService.getRootGroupById(groupId, tenantId);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public GroupModel removeRole(GroupModel groupModel, RoleModel role, String tenantId, String username, boolean testRemoveRole) {
        return groupService.removeRole(groupModel, role, tenantId, username, testRemoveRole);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public GroupModel assignRoleToGroup(String groupId, RoleModel roleModel, String tenantId, String username, boolean testAssignRole) throws Exception {
        return groupService.assignRoleToGroup(groupId, roleModel, tenantId, username, testAssignRole);
    }


}


