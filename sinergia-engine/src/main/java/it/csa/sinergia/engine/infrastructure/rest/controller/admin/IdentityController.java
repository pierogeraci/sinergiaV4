package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import it.csa.sinergia.engine.application.inputport.IdentityManagement;
import it.csa.sinergia.engine.application.mapper.GroupDto2DomainGroupMapper;
import it.csa.sinergia.engine.application.mapper.ProfileDto2DomainProfileMapper;
import it.csa.sinergia.engine.application.mapper.RoleDto2DomainRoleMapper;
import it.csa.sinergia.engine.application.mapper.UserDto2DomainUserMapper;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.GroupDto;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ProfileDto;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.RoleDto;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.UserDto;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/identity")
public class IdentityController {
    private final IdentityManagement identityManagement;
    private final GroupDto2DomainGroupMapper groupDto2DomainGroupMapper;
    private final RoleDto2DomainRoleMapper roleDto2DomainRoleMapper;
    private final UserDto2DomainUserMapper userDto2DomainUserMapper;

    private final SecurityUtils securityUtils;
    private final ProfileDto2DomainProfileMapper profileDto2DomainProfileMapper;

    public IdentityController(IdentityManagement identityServiceTXFacade, GroupDto2DomainGroupMapper groupDto2DomainGroupMapper, RoleDto2DomainRoleMapper roleDto2DomainRoleMapper, UserDto2DomainUserMapper userDto2DomainUserMapper, SecurityUtils securityUtils, ProfileDto2DomainProfileMapper profileDto2DomainProfileMapper) {
        this.identityManagement = identityServiceTXFacade;
        this.groupDto2DomainGroupMapper = groupDto2DomainGroupMapper;
        this.roleDto2DomainRoleMapper = roleDto2DomainRoleMapper;
        this.userDto2DomainUserMapper = userDto2DomainUserMapper;
        this.securityUtils = securityUtils;
        this.profileDto2DomainProfileMapper = profileDto2DomainProfileMapper;
    }

    @GetMapping("/roles/{roleId}")
    public ResponseEntity<RoleDto> getRoleById(@PathVariable String roleId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        RoleModel roleModel = identityManagement.getRoleById(roleId, tenantId);
        RoleDto roleDto = roleDto2DomainRoleMapper.domainObj2InputRequestObj(roleModel);
        return ResponseEntity.ok(roleDto);
    }

    @GetMapping("/roles/group/{groupId}")
    public ResponseEntity<List<RoleDto>> getRoleByGroupId(@PathVariable String groupId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        List<RoleModel> roles = identityManagement.getRoleByGroupId(groupId, tenantId);
        List<RoleDto> roleDtos = roles.stream()
                .map(roleDto2DomainRoleMapper::domainObj2InputRequestObj)
                .toList();
        return ResponseEntity.ok(roleDtos);
    }

    @GetMapping("/roles/user/{userId}")
    public ResponseEntity<List<RoleDto>> getRoleByUserId(@PathVariable String userId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        List<RoleModel> roles = identityManagement.getRoleByUserId(userId, tenantId);
        List<RoleDto> roleDtos = roles.stream()
                .map(roleDto2DomainRoleMapper::domainObj2InputRequestObj)
                .toList();
        return ResponseEntity.ok(roleDtos);
    }

    @GetMapping("/group/role/{roleId}")
    public ResponseEntity<GroupDto> getGroupByRoleId(@PathVariable String roleId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        GroupModel groupModel = identityManagement.getGroupByRoleId(roleId, tenantId);
        GroupDto groupDto = groupDto2DomainGroupMapper.domainObj2InputRequestObj(groupModel);
        return ResponseEntity.ok(groupDto);
    }

    @GetMapping("/users/role/{roleId}")
    public ResponseEntity<List<UserDto>> getUserByRoleId(@PathVariable String roleId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        List<UserModel> users = identityManagement.getUserByRoleId(roleId, tenantId);
        List<UserDto> userDtos = users.stream()
                .map(userDto2DomainUserMapper::domainObj2InputRequestObj)
                .toList();
        return ResponseEntity.ok(userDtos);
    }

    @GetMapping("/profiles/user/{userId}")
    public ResponseEntity<List<ProfileDto>> getProfilesByUserId(@PathVariable String userId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        List<SinergiaProfileModel> users = identityManagement.getProfileByUserId(userId, tenantId);
        List<ProfileDto> profileDtos = users.stream()
                .map(profileDto2DomainProfileMapper::domainObj2InputRequestObj)
                .toList();
        return ResponseEntity.ok(profileDtos);
    }

    @GetMapping("/profiles/role/{roleId}")
    public ResponseEntity<List<ProfileDto>> getProfilesByRoleId(@PathVariable String roleId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        List<SinergiaProfileModel> profiles = identityManagement.getProfileByRoleId(roleId, tenantId);
        List<ProfileDto> profileDtos = profiles.stream()
                .map(profileDto2DomainProfileMapper::domainObj2InputRequestObj)
                .toList();
        return ResponseEntity.ok(profileDtos);
    }

    @PostMapping("assign/group/{groupId}")
    public ResponseEntity<RoleDto> assignRoleToGroup(@PathVariable String groupId, @RequestBody RoleDto roleDto) throws Exception {
        String tenantId = securityUtils.getRealmNameFromToken();
        String opUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        RoleModel roleModel = roleDto2DomainRoleMapper.inputRequestObj2DomainObj(roleDto);
        RoleModel role = identityManagement.assignRoleToGroup(groupId, roleModel, tenantId, opUser, false);
        RoleDto restult = roleDto2DomainRoleMapper.domainObj2InputRequestObj(role);
        return ResponseEntity.ok(restult);
    }

    @PutMapping("remove/role/{roleId}/group/{groupId}")
    public ResponseEntity<GroupDto> removeRoleFromGroup(@PathVariable String groupId, @PathVariable String roleId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        String opUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        GroupModel groupModel = identityManagement.removeRoleFromGroup(groupId, roleId, tenantId, opUser, false);
        GroupDto groupDto = groupDto2DomainGroupMapper.domainObj2InputRequestObj(groupModel);
        return ResponseEntity.ok(groupDto);
    }

    @PutMapping("roles/assign")
    public ResponseEntity<ProfileDto> assignUserToRole(@RequestBody ProfileDto profileDto) {
        String tenantId = securityUtils.getRealmNameFromToken();
        String opUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        SinergiaProfileModel profile = profileDto2DomainProfileMapper.inputRequestObj2DomainObj(profileDto);
        SinergiaProfileModel profileModel = identityManagement.assignUserToRole(profile, tenantId, opUser, false);
        ProfileDto result = profileDto2DomainProfileMapper.domainObj2InputRequestObj(profileModel);
        return ResponseEntity.ok(result);
    }

    @PutMapping("roles/{roleId}/remove")
    public ResponseEntity<RoleDto> removeUserFromRole(@PathVariable String roleId, @RequestBody ProfileDto profileDto) {
        String tenantId = securityUtils.getRealmNameFromToken();
        String opUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String userId = profileDto.getUserId();
        RoleModel roleModel = identityManagement.removeUserFromRole(roleId, userId, tenantId, opUser, false);
        RoleDto roleDto = roleDto2DomainRoleMapper.domainObj2InputRequestObj(roleModel);
        return ResponseEntity.ok(roleDto);
    }

    @DeleteMapping("profiles/{profileId}")
    public ResponseEntity<Void> deleteProfile(@PathVariable String profileId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        String opUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();

        identityManagement.deleteProfileById(profileId, tenantId, opUser);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("profiles/{profileId}")
    public ResponseEntity<ProfileDto> updateProfile(@PathVariable String profileId, @RequestBody ProfileDto profileDto) {
        String tenantId = securityUtils.getRealmNameFromToken();
        String opUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        SinergiaProfileModel profileModel = profileDto2DomainProfileMapper.inputRequestObj2DomainObj(profileDto);
        SinergiaProfileModel updatedProfile = identityManagement.updateProfile(profileModel, tenantId, opUser);
        ProfileDto updatedProfileDto = profileDto2DomainProfileMapper.domainObj2InputRequestObj(updatedProfile);
        return ResponseEntity.ok(updatedProfileDto);
    }

    @DeleteMapping("groups/{groupId}")
    public ResponseEntity<Void> deleteGroup(@PathVariable String groupId) throws Exception {
        String tenantId = securityUtils.getRealmNameFromToken();
        String opUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        identityManagement.deleteGroupById(groupId, tenantId, opUser, false);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("users/{userId}")
    public ResponseEntity<Void> deleteUser(@PathVariable String userId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        String opUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        identityManagement.deleteUserById(userId, tenantId, opUser, false);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("roles/{roleId}")
    public ResponseEntity<Void> deleteRole(@PathVariable String roleId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        String opUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        identityManagement.deleteRoleById(roleId, tenantId, opUser, false);
        return ResponseEntity.noContent().build();
    }
}
