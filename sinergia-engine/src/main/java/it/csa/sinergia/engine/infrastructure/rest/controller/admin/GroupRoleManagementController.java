package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import it.csa.sinergia.engine.application.inputport.GroupManagementInterface;
import it.csa.sinergia.engine.application.inputport.IdentityManagement;
import it.csa.sinergia.engine.application.inputport.RoleManagementInterface;
import it.csa.sinergia.engine.application.mapper.GroupDto2DomainGroupMapper;
import it.csa.sinergia.engine.application.mapper.RoleDto2DomainRoleMapper;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.GroupDto;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.RoleDto;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

import static it.csa.sinergia.engine.infrastructure.mapper.MapperUtility.mapChildren;

@RestController
@RequestMapping("/api/groups")
public class GroupRoleManagementController {

    private final GroupManagementInterface groupService;
    private final SecurityUtils securityUtils;
    private final GroupDto2DomainGroupMapper groupDto2DomainGroupMapper;
    private final RoleManagementInterface roleService;
    private final RoleDto2DomainRoleMapper roleDto2DomainRoleMapper;
    private final IdentityManagement identityManagement;

    public GroupRoleManagementController(GroupManagementInterface groupServiceTXFacade, SecurityUtils securityUtils,
                                         GroupDto2DomainGroupMapper groupDto2DomainGroupMapper, RoleManagementInterface roleServiceTXFacade,
                                         RoleDto2DomainRoleMapper roleDto2DomainRoleMapper, IdentityManagement identityManagement) {
        this.groupService = groupServiceTXFacade;
        this.securityUtils = securityUtils;
        this.groupDto2DomainGroupMapper = groupDto2DomainGroupMapper;
        this.roleService = roleServiceTXFacade;
        this.roleDto2DomainRoleMapper = roleDto2DomainRoleMapper;
        this.identityManagement = identityManagement;
    }


    @GetMapping("/")
    public ResponseEntity<List<GroupDto>> getGroups() {
        String tenantId = securityUtils.getRealmNameFromToken();
        List<GroupModel> optionalList = groupService.getAllGroups(tenantId);
        List<GroupDto> result = mapChildren(optionalList, groupDto2DomainGroupMapper::domainObj2InputRequestObj);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/root")
    public ResponseEntity<List<GroupDto>> getRootGroups() {
        String tenantId = securityUtils.getRealmNameFromToken();
        List<GroupModel> optionalList = groupService.getRootGroups(tenantId);
        List<GroupDto> result = new ArrayList<>();
        for (GroupModel model : optionalList) {
            result.add(groupDto2DomainGroupMapper.domainObj2InputRequestObj(model));
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/getRootGroupById/{id}")
    public ResponseEntity<GroupDto> getRootGroupById(@PathVariable String id) {
        String tenantId = securityUtils.getRealmNameFromToken();
        GroupModel currentRootGroupModel = groupService.getRootGroupById(id, tenantId);
        return ResponseEntity.ok(groupDto2DomainGroupMapper.domainObj2InputRequestObj(currentRootGroupModel));
    }

    @GetMapping("/{id}")
    public ResponseEntity<GroupDto> getGroupById(@PathVariable String id) {
        String tenantId = securityUtils.getRealmNameFromToken();
        GroupModel groupModel = groupService.getGroupById(id, tenantId);
        return ResponseEntity.ok(groupDto2DomainGroupMapper.domainObj2InputRequestObj(groupModel));
    }

    @GetMapping("/exclude/{id}")
    public ResponseEntity<List<GroupDto>> getAllGroupMinusId(@PathVariable String id) {
        String tenantId = securityUtils.getRealmNameFromToken();
        List<GroupModel> groupModel = groupService.getAllGroups(tenantId);
        List<GroupDto> result = mapChildren(groupModel, groupDto2DomainGroupMapper::domainObj2InputRequestObj);
        return ResponseEntity.ok((id != null && !id.isBlank()) ? result.stream().filter(dto -> !dto.getId().equals(id)).toList() : result);
    }

    @PostMapping("/")
    public ResponseEntity<GroupDto> createGroup(@RequestBody GroupDto group) throws Exception {
        String tenantId = securityUtils.getRealmNameFromToken();
        String username = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        GroupModel groupModel = groupDto2DomainGroupMapper.inputRequestObj2DomainObj(group);
        GroupModel created = groupService.createGroup(groupModel, tenantId, username, false);
        return ResponseEntity.ok(groupDto2DomainGroupMapper.domainObj2InputRequestObj(created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<GroupDto> updateGroup(@PathVariable String id, @RequestBody GroupDto group) throws Exception {
        String tenantId = securityUtils.getRealmNameFromToken();
        GroupModel groupModel = groupDto2DomainGroupMapper.inputRequestObj2DomainObj(group);
        String username = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        GroupModel updated = groupService.updateGroup(id, groupModel, tenantId, username, false);
        return ResponseEntity.ok(groupDto2DomainGroupMapper.domainObj2InputRequestObj(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGroup(@PathVariable String id) throws Exception {
        String tenantId = securityUtils.getRealmNameFromToken();
        String username = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        //groupService.deleteGroup(id, tenantId, username, false);
        identityManagement.deleteGroupById(id, tenantId, username, false);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{roleId}/roles")
    public ResponseEntity<RoleDto> updateRole(@PathVariable String roleId, @RequestBody RoleDto role) throws Exception {
        String tenantId = securityUtils.getRealmNameFromToken();
        String username = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        RoleModel roleModel = roleDto2DomainRoleMapper.inputRequestObj2DomainObj(role);
        RoleModel updated = roleService.updateRole(roleId, roleModel, tenantId, username);
        return ResponseEntity.ok(roleDto2DomainRoleMapper.domainObj2InputRequestObj(updated));
    }
}
