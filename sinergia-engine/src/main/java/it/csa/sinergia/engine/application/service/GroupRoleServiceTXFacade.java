package it.csa.sinergia.engine.application.service;

import it.csa.sinergia.engine.application.inputport.GroupRoleManagementInterface;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.service.GroupRoleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public class GroupRoleServiceTXFacade implements GroupRoleManagementInterface {

    private final GroupRoleService groupRoleService;

    public GroupRoleServiceTXFacade(GroupRoleService groupRoleService) {
        this.groupRoleService = groupRoleService;
    }

    @Override
    public List<RoleModel> getRolesOfGroup(String groupId, String tenantId) {
        return groupRoleService.getRolesOfGroup(groupId, tenantId);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public GroupModel assignRoleToGroup(String groupId, RoleModel roleModel, String tenantId, String username) throws Exception {
        return groupRoleService.assignRoleToGroup(groupId, roleModel, tenantId, username);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public GroupModel unassignRoleToGroup(String groupId, String roleId, String tenantId, String username) throws Exception {
        return groupRoleService.unassignRoleToGroup(groupId, roleId, tenantId, username);
    }

}


