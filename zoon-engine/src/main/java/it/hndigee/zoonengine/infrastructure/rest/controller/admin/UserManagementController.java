package it.hndigee.zoonengine.infrastructure.rest.controller.admin;

import it.hndigee.zoonengine.application.inputport.UserManagementInterface;
import it.hndigee.zoonengine.application.mapper.ProfileDto2DomainProfileMapper;
import it.hndigee.zoonengine.application.mapper.RoleDto2DomainRoleMapper;
import it.hndigee.zoonengine.application.mapper.UserDto2DomainUserMapper;
import it.hndigee.zoonengine.domain.model.UserModel;
import it.hndigee.zoonengine.domain.model.search.SearchCriteria;
import it.hndigee.zoonengine.infrastructure.persistence.MongoDbAdapter;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ProfileDto;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.RoleDto;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.UserDto;
import it.hndigee.zoonengine.infrastructure.rest.data.response.search.SearchResults;
import it.hndigee.zoonengine.infrastructure.security.SecurityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
public class UserManagementController {

    private final UserManagementInterface userManagementInterface;
    private final UserDto2DomainUserMapper userDto2DomainUserMapper;
    private final RoleDto2DomainRoleMapper roleDto2DomainRoleMapper;
    private final ProfileDto2DomainProfileMapper profileDto2DomainProfileMapper;
    private final SecurityUtils securityUtils;
    private final MongoDbAdapter mongoDbAdapter;

    public UserManagementController(UserManagementInterface userServiceTXFacade, UserDto2DomainUserMapper userDto2DomainUserMapper, RoleDto2DomainRoleMapper roleDto2DomainRoleMapper, ProfileDto2DomainProfileMapper profileDto2DomainProfileMapper, SecurityUtils securityUtils, MongoDbAdapter mongoDbAdapter) {
        this.userManagementInterface = userServiceTXFacade;
        this.userDto2DomainUserMapper = userDto2DomainUserMapper;
        this.roleDto2DomainRoleMapper = roleDto2DomainRoleMapper;
        this.profileDto2DomainProfileMapper = profileDto2DomainProfileMapper;
        this.securityUtils = securityUtils;
        this.mongoDbAdapter = mongoDbAdapter;
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserDto> getUserById(@PathVariable String userId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        UserModel userModel = userManagementInterface.getUserById(userId, tenantId);
        return ResponseEntity.ok(userDto2DomainUserMapper.domainObj2InputRequestObj(userModel));
    }

    @GetMapping
    public ResponseEntity<List<UserDto>> getAllUsers() {
        String tenantId = securityUtils.getRealmNameFromToken();
        List<UserModel> users = userManagementInterface.getAllUsers(tenantId);
        List<UserDto> list = users.stream().map(userDto2DomainUserMapper::domainObj2InputRequestObj).toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/searchUser")
    public ResponseEntity<SearchResults<UserDto>> searchUsers(@RequestBody SearchCriteria criteria) {
        String tenantId = securityUtils.getRealmNameFromToken();
        SearchResults<UserModel> userModels = userManagementInterface.searchUsers(criteria, tenantId);
        SearchResults<UserDto> userDtos = new SearchResults<>();
        userDtos.setItems(userModels.getItems().stream().map(userDto2DomainUserMapper::domainObj2InputRequestObj).toList());
        userDtos.setPageNumber(userModels.getPageNumber());
        userDtos.setPageSize(userModels.getPageSize());
        userDtos.setTotalElements(userModels.getTotalElements());
        userDtos.setTotalPages(userModels.getTotalPages());
        return ResponseEntity.ok(userDtos);
    }

    @PostMapping
    public ResponseEntity<UserDto> createUser(@RequestBody UserDto userDto) {
        String tenantId = securityUtils.getRealmNameFromToken();
        String opUser = "admin";
//        String opUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        UserModel userModel = userDto2DomainUserMapper.inputRequestObj2DomainObj(userDto);
        UserModel created = userManagementInterface.createUser(userModel, tenantId, opUser, false);
        return ResponseEntity.ok(userDto2DomainUserMapper.domainObj2InputRequestObj(created));
    }

    @PutMapping("/{userId}")
    public ResponseEntity<UserDto> modifyUser(@PathVariable String userId, @RequestBody UserDto userDto) throws IOException {
        String tenantId = securityUtils.getRealmNameFromToken();
        String opUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        UserModel userModel = userDto2DomainUserMapper.inputRequestObj2DomainObj(userDto);
        UserModel updated = userManagementInterface.modifyUser(userId, userModel, tenantId, opUser, false);
        return ResponseEntity.ok(userDto2DomainUserMapper.domainObj2InputRequestObj(updated));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> deleteUser(@PathVariable String userId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        String opUser = "admin";
//        String opUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        userManagementInterface.deleteUser(userId, tenantId, opUser, false);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{userId}/roles")
    public ResponseEntity<List<RoleDto>> getUserRoles(@PathVariable String userId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        List<RoleDto> roles = userManagementInterface.getRolesById(userId, tenantId).stream().map(roleDto2DomainRoleMapper::domainObj2InputRequestObj).toList();
        return ResponseEntity.ok(roles);
    }

    @GetMapping("/{userId}/profiles")
    public ResponseEntity<List<ProfileDto>> getUserProfiles(@PathVariable String userId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        List<ProfileDto> profiles = userManagementInterface.getProfilesById(userId, tenantId)
                .stream().map(profileDto2DomainProfileMapper::domainObj2InputRequestObj)
                .collect(Collectors.toList());
        return ResponseEntity.ok(profiles);
    }

    @PutMapping("/{userId}/reset")
    public ResponseEntity<Void> resetPasswordTemp(
            @PathVariable String userId,
            @RequestParam String newPassword) {

        String tenantId = securityUtils.getRealmNameFromToken();
        String opUser = String.valueOf(
                securityUtils.getCurrentUserInfo().getOrDefault("preferred_username", "system")
        );

        // FIX (Piero Geraci): il controllo era sull'username letterale "admin": qualunque altro
        // amministratore riceveva 400 e, viceversa, bastava chiamarsi "admin" per resettare
        // password altrui. Ora l'autorizzazione è strettamente basata sul ruolo "admin"
        // nel claim profile-roles del token (nessun fallback sull'username).
        boolean isAdmin;
        try {
            List<String> roles = securityUtils.getProfileRolesFromToken();
            isAdmin = roles != null && roles.stream()
                    .anyMatch(r -> r != null && r.equalsIgnoreCase("admin"));
        } catch (Exception e) {
            // claim ruoli assente o token non disponibile: nega
            isAdmin = false;
        }
        if (!isAdmin) {
            throw new IllegalArgumentException("Only admin can reset password");
        }

        userManagementInterface.resetPasswordByAdminTemp(userId, tenantId, opUser, newPassword);
        return ResponseEntity.noContent().build(); // 204
    }

    @DeleteMapping("/{database}/collections/{collection}")
    public ResponseEntity<Void> dropCollection(
            @PathVariable String database,
            @PathVariable String collection) {


        // Invoca la tua funzione
        mongoDbAdapter.dropCollection(database, collection);

        // 204 No Content
        return ResponseEntity.noContent().build();
    }


}
