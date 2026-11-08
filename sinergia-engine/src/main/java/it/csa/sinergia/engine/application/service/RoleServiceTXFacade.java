package it.csa.sinergia.engine.application.service;

import it.csa.sinergia.engine.application.inputport.RoleManagementInterface;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.service.RoleService;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public class RoleServiceTXFacade implements RoleManagementInterface {

    private final RoleService roleService;

    public RoleServiceTXFacade(RoleService roleService) {
        this.roleService = roleService;
    }

    @Override
    public RoleModel getRoleById(String roleId, String tenantId) {
        return roleService.getRoleById(roleId, tenantId);
    }

    @Override
    public List<RoleModel> getAllRoles(String tenantId) {
        return roleService.getAllRoles(tenantId);
    }

    @Override
    public List<RoleModel> getRolesByGroup(String groupId, String tenantId) {
        return roleService.getRolesByGroup(groupId, tenantId);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public RoleModel createRole(RoleModel role, String tenantId, String username, boolean testCreate) {
        return roleService.createRole(role, tenantId, username, testCreate);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public RoleModel updateRole(String roleId, RoleModel role, String tenantId, String username) {
        return roleService.updateRole(roleId, role, tenantId, username);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public void deleteRole(String roleId, String tenantId, String username, boolean testDelete) {
        roleService.deleteRole(roleId, tenantId, username, testDelete);
    }

    @Override
    public RoleModel getRoleByName(String roleName, String tenantId) {
        return roleService.getRoleByName(roleName, tenantId);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public RoleModel addUserToRole(String roleId, UserModel user, String tenantId, String username) {
        return roleService.addUserToRole(roleId, user, tenantId, username);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public RoleModel removeUserFromRole(String roleId, UserModel user, String tenantId, String username) {
        return roleService.removeUserFromRole(roleId, user, tenantId, username);
    }
}
