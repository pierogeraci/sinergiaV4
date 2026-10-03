package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.application.mapper.ProfileDto2DomainProfileMapper;
import it.csa.sinergia.engine.application.mapper.RoleDto2DomainRoleMapper;
import it.csa.sinergia.engine.application.mapper.UserDto2DomainUserMapper;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ProfileDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.UserSinergiaDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ProfileDto;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.RoleDto;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.UserDto;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.CurrentUserContextDto;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_PROFILE_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_USER_COLLECTION;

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

    /**
     * Dati applicativi dell'utente autenticato. Il token identifica il record,
     * mentre anagrafica, profilo e ruolo provengono sempre dall'IDM.
     */
    @GetMapping("/current")
    public ResponseEntity<CurrentUserContextDto> getCurrentUserContext() {
        return ResponseEntity.ok(toCurrentUserContext(findCurrentApplicationUser()));
    }

    /**
     * Imposta il profilo attivo senza un nuovo login. Il profilo deve essere
     * abilitato e appartenere all'utente autenticato.
     */
    @PutMapping("/current/profile/{profileId}")
    public ResponseEntity<CurrentUserContextDto> selectCurrentUserProfile(@PathVariable String profileId) {
        UserSinergiaDocument user = findCurrentApplicationUser();
        ProfileDocument selected = collectProfiles(user).stream()
                .filter(profile -> profile.getId() != null && profile.getId().toHexString().equals(profileId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Profilo non disponibile per l'utente autenticato"));
        user.setDefaultProfile(selected);
        UpdateResult updateResult = mongoDbAdapter.update(
                user, securityUtils.getRealmNameFromToken(), ZOON_USER_COLLECTION);
        if (updateResult.getMatchedCount() == 0) {
            throw new IllegalStateException("Impossibile aggiornare il profilo dell'utente");
        }
        return ResponseEntity.ok(toCurrentUserContext(user));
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

    private UserSinergiaDocument findCurrentApplicationUser() {
        String tenantId = securityUtils.getRealmNameFromToken();
        Optional<UserSinergiaDocument> user = mongoDbAdapter.findDocumentByFieldEqualsTo(
                "keycloakId", securityUtils.getSubjectFromToken(), tenantId,
                ZOON_USER_COLLECTION, UserSinergiaDocument.class);
        if (user.isEmpty()) {
            // Compatibilità per gli ambienti legacy: usa comunque solo il
            // claim firmato del token, mai un valore ricevuto dal browser.
            user = mongoDbAdapter.findDocumentByFieldEqualsTo(
                    "username", securityUtils.getUsernameFromToken(), tenantId,
                    ZOON_USER_COLLECTION, UserSinergiaDocument.class);
        }
        return user.orElseThrow(() -> new IllegalArgumentException(
                "Utente autenticato non configurato nella gestione utenti"));
    }

    private CurrentUserContextDto toCurrentUserContext(UserSinergiaDocument user) {
        List<ProfileDocument> profiles = collectProfiles(user);
        String defaultId = profileId(user.getDefaultProfile());
        CurrentUserContextDto.Profile defaultProfile = profileDto(user.getDefaultProfile(), false);
        CurrentUserContextDto.Profile activeProfile = defaultId == null ? null : profiles.stream()
                .filter(profile -> defaultId.equals(profileId(profile)))
                .findFirst()
                .map(profile -> profileDto(profile, true))
                .orElse(null);
        return new CurrentUserContextDto(
                new CurrentUserContextDto.User(
                        user.getId() != null ? user.getId().toHexString() : null,
                        user.getFirstName(),
                        user.getLastName(),
                        user.getEmail()),
                activeProfile,
                defaultProfile,
                profiles.stream()
                        .map(profile -> profileDto(profile, Objects.equals(profileId(profile), defaultId)))
                        .toList());
    }

    private List<ProfileDocument> collectProfiles(UserSinergiaDocument user) {
        String tenantId = securityUtils.getRealmNameFromToken();
        List<ProfileDocument> persistedProfiles = user.getId() == null
                ? List.of()
                : mongoDbAdapter.findDocumentListByFieldEqualsTo(
                        "userId", user.getId(), tenantId, ZOON_PROFILE_COLLECTION, ProfileDocument.class);
        Map<String, ProfileDocument> uniqueProfiles = new LinkedHashMap<>();
        persistedProfiles.forEach(profile -> addEnabledProfile(uniqueProfiles, profile));
        if (user.getProfileList() != null) {
            user.getProfileList().forEach(profile -> addEnabledProfile(uniqueProfiles, profile));
        }
        return uniqueProfiles.values().stream()
                .sorted(Comparator.comparing(profile -> profile.getLabel() != null
                        ? profile.getLabel() : profile.getName(), Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
    }

    private void addEnabledProfile(Map<String, ProfileDocument> profiles, ProfileDocument profile) {
        if (profile == null || Boolean.FALSE.equals(profile.getEnabled())) {
            return;
        }
        String key = profileId(profile);
        profiles.putIfAbsent(key != null ? key : "name:" + profile.getName(), profile);
    }

    private CurrentUserContextDto.Profile profileDto(ProfileDocument profile, boolean current) {
        if (profile == null) {
            return null;
        }
        return new CurrentUserContextDto.Profile(
                profileId(profile),
                profile.getName(),
                profile.getLabel(),
                profile.getRoleName(),
                current);
    }

    private String profileId(ProfileDocument profile) {
        return profile != null && profile.getId() != null ? profile.getId().toHexString() : null;
    }


}
