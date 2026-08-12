package it.hndigee.zoon.user.manager.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.user.manager.aop.annotations.TrackTime;
import it.hndigee.zoon.user.manager.model.Organization;
import it.hndigee.zoon.user.manager.model.dto.RoleDefinitionAdminUpdateDTO;
import it.hndigee.zoon.user.manager.repository.OrganizationRepository;
import it.hndigee.zoon.user.manager.services.OrganizationService;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_ORGANIZATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/organizations")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_ORGANIZATION)
public class OrganizationController extends SearchAbstractController<Organization, Long> {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param service    {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public OrganizationController(OrganizationRepository repository, OrganizationService service) {
        super(repository);
        this.service = service;
    }

    private final OrganizationService service;

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ORGANIZATION)
    public ResponseEntity<Organization> getOrganizationByPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable() Long id) {
        Organization objectBean = super.findByPK(id);
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE_ORGANIZATION_LOGO}
     *
     * @param id   {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param file {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/{id}/logo")
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_ORGANIZATION_LOGO)
    @Transactional
    public ResponseEntity<Organization> saveLogo(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @PathVariable() Long id,
                                                 @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody MultipartFile file) throws IOException {
        return new ResponseEntity<>(service.saveLogo(this.getOrganizationByPK(id).getBody(), file), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_ORGANIZATION_LOGO}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/{id}/logo")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_ORGANIZATION_LOGO)
    @Transactional
    public ResponseEntity<Organization> deleteLogo(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @PathVariable() Long id) {
        return new ResponseEntity<>(service.deleteLogo(this.getOrganizationByPK(id).getBody()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_COUNT_QUERY}
     *
     * @param searchId {@value ConstantsDoc#DOC_USED_SEARCH_KEY}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/search/count/")
    @Operation(description = ConstantsDoc.METHOD_ADMIN_COUNT_QUERY)
    public ResponseEntity<Object> getCount(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_KEY, required = true) @RequestHeader() String searchId) {
        return new ResponseEntity<>(service.getCount(searchId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_LOGO}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{id}/logo")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_LOGO)
    @Transactional
    public ResponseEntity<String> getLogo(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable() Long id) {
        return new ResponseEntity<>(service.getLogo(this.getOrganizationByPK(id).getBody()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PASSWORD_EXPIRATION_DATE}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/user/password/expiration/date/")
    @Operation(description = ConstantsDoc.METHOD_GET_USER_PASSWORD_EXPIRATION_DATE)
    @Transactional
    public ResponseEntity<Object> getUserPasswordExpirationDate(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(service.getUserPasswordExpirationDate(jcrUUID), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_CHANGE_USER_PASSWORD}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/user/password/")
    @Operation(description = ConstantsDoc.METHOD_ADMIN_CHANGE_USER_PASSWORD)
    @Transactional
    public ResponseEntity<Object> changeUserPassword(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID,
                                                     @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID) @RequestHeader(required = false) String password,
                                                     @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String expired) {
        return new ResponseEntity<>(service.changeUserPassword(jcrUUID, password, expired), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_ROLE_DEFINITION}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/roleDefinitions/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_ROLE_DEFINITION)
    @Transactional
    public ResponseEntity<Object> getRoleDefinition(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(service.getRoleDefinition(jcrUUID), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_ROLE_DEFINITION}
     *
     * @param roleDefinition {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/roleDefinitions/")
    @Operation(description = ConstantsDoc.METHOD_POST_ORGANIZATION_ROLE_DEFINITION)
    @Transactional
    public ResponseEntity<Object> createRoleDefinition(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestBody() Object roleDefinition) {
        return new ResponseEntity<>(service.createRoleDefinition(roleDefinition), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_ROLE_DEFINITION}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param roleDefinition {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/roleDefinitions/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ORGANIZATION_ROLE_DEFINITION)
    @Transactional
    public ResponseEntity<Object> updateRoleDefinition(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID,
                                                       @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestBody() Object roleDefinition) {
        return new ResponseEntity<>(service.updateRoleDefinition(jcrUUID, roleDefinition), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_ROLE_DEFINITION_ADMIN}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/roleDefinitionAdmin/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_ROLE_DEFINITION_ADMIN)
    @Transactional
    public ResponseEntity<Object> getRoleDefinitionAdmin(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(service.getRoleDefinitionAdmin(jcrUUID), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_ROLE_DEFINITION_ADMIN}
     *
     * @param roleDefinitionAdminUpdateDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/roleDefinitionAdmin/")
    @Operation(description = ConstantsDoc.METHOD_POST_ORGANIZATION_ROLE_DEFINITION_ADMIN)
    @Transactional
    public ResponseEntity<Object> createRoleDefinitionAdmin(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestBody() RoleDefinitionAdminUpdateDTO roleDefinitionAdminUpdateDTO) {
        return new ResponseEntity<>(service.createRoleDefinitionAdmin(roleDefinitionAdminUpdateDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_ROLE_DEFINITION_ADMIN}
     *
     * @param jcrUUID                      {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param roleDefinitionAdminUpdateDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/roleDefinitionAdmin/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ORGANIZATION_ROLE_DEFINITION_ADMIN)
    @Transactional
    public ResponseEntity<Object> updateRoleDefinitionAdmin(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID,
                                                            @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestBody() RoleDefinitionAdminUpdateDTO roleDefinitionAdminUpdateDTO) {
        return new ResponseEntity<>(service.updateRoleDefinitionAdmin(jcrUUID, roleDefinitionAdminUpdateDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIGRAMMA}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/organigramma/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIGRAMMA)
    @Transactional
    public ResponseEntity<Object> getOrganigramma() {
        return new ResponseEntity<>(service.getOrganigramma(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_ROLES_SEARCH}
     *
     * @param search {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/roles/search/")
    @Operation(description = ConstantsDoc.METHOD_GET_USER_ROLES_SEARCH)
    @Transactional
    public ResponseEntity<Object> searchRolesForProfile(@Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestHeader() String search) {
        return new ResponseEntity<>(service.searchRolesForProfile(search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_USER}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/user/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_USER)
    @Transactional
    public ResponseEntity<Object> getUser(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(service.getUser(jcrUUID), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_USER}
     *
     * @param user {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/user/")
    @Operation(description = ConstantsDoc.METHOD_POST_ORGANIZATION_USER)
    @Transactional
    public ResponseEntity<Object> createUser(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestBody() Object user) {
        return new ResponseEntity<>(service.createUser(user), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_USER}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param user    {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/user/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ORGANIZATION_USER)
    @Transactional
    public ResponseEntity<Object> updateUser(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID,
                                             @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestBody() Object user) {
        return new ResponseEntity<>(service.updateUser(jcrUUID, user), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ORGANIZATION_GET_USER_ROLE_INFO}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/user/role/")
    @Operation(description = ConstantsDoc.METHOD_ORGANIZATION_GET_USER_ROLE_INFO)
    @Transactional
    public ResponseEntity<Object> getUserRole(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(service.getUserRole(jcrUUID), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_ROLE}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/role/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_ROLE)
    @Transactional
    public ResponseEntity<Object> getRole(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(service.getRole(jcrUUID), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_ROLE}
     *
     * @param role {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/role/")
    @Operation(description = ConstantsDoc.METHOD_POST_ORGANIZATION_ROLE)
    @Transactional
    public ResponseEntity<Object> createRole(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestBody() Object role) {
        return new ResponseEntity<>(service.createRole(role), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_ROLE}
     *
     * @param jcrUUID {@value ConstantsDoc#FIELD_ROLE_JCR_UUID}
     * @param role    {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/role/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ORGANIZATION_ROLE)
    @Transactional
    public ResponseEntity<Object> updateRole(@Parameter(description = ConstantsDoc.FIELD_ROLE_JCR_UUID, required = true) @RequestHeader() String jcrUUID,
                                             @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestBody() Object role) {
        return new ResponseEntity<>(service.updateRole(jcrUUID, role), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_GROUP}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/group/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_GROUP)
    @Transactional
    public ResponseEntity<Object> getGroup(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(service.getGroup(jcrUUID), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_GROUP}
     *
     * @param group {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/group/")
    @Operation(description = ConstantsDoc.METHOD_POST_ORGANIZATION_GROUP)
    @Transactional
    public ResponseEntity<Object> createGroup(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestBody() Object group) {
        return new ResponseEntity<>(service.createGroup(group), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_GROUP}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param group   {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/group/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ORGANIZATION_GROUP)
    @Transactional
    public ResponseEntity<Object> updateGroup(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID,
                                              @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestBody() Object group) {
        return new ResponseEntity<>(service.updateGroup(jcrUUID, group), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_GROUP_CONTAINERS}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/group/container/search/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_GROUP_CONTAINERS)
    @Transactional
    public ResponseEntity<Object> getGroupContainer(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID) @RequestHeader(required = false) String jcrUUID,
                                                    @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String search) {
        return new ResponseEntity<>(service.getGroupContainer(jcrUUID, search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_PROFILE}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/profile/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_PROFILE)
    @Transactional
    public ResponseEntity<Object> getProfile(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(service.getProfile(jcrUUID), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_PROFILE}
     *
     * @param profile {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/profile/")
    @Operation(description = ConstantsDoc.METHOD_POST_ORGANIZATION_PROFILE)
    @Transactional
    public ResponseEntity<Object> createProfile(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestBody() Object profile) {
        return new ResponseEntity<>(service.createProfile(profile), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_PROFILE}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param profile {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/profile/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ORGANIZATION_PROFILE)
    @Transactional
    public ResponseEntity<Object> updateProfile(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID,
                                                @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestBody() Object profile) {
        return new ResponseEntity<>(service.updateProfile(jcrUUID, profile), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_WEAKREFERENCE_ENTITY_TYPE}
     *
     * @param entityType   {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param search       {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/search/entityType/")
    @Operation(description = ConstantsDoc.METHOD_GET_WEAKREFERENCE_ENTITY_TYPE)
    @Transactional
    public ResponseEntity<Object> executeQueryEntityType(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String entityType,
                                                         @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String search) {
        return new ResponseEntity<>(service.executeQueryEntityType(entityType, search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GROUP_PREVIEW}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/group/preview/{jcrUUID}")
    @Operation(description = ConstantsDoc.METHOD_GROUP_PREVIEW)
    public ResponseEntity<Object> getPreviewGroup(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable() String jcrUUID) {
        return new ResponseEntity<>(service.getPreviewGroupOrOrganization(jcrUUID), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PROFILE_PREVIEW}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/profile/preview/{jcrUUID}")
    @Operation(description = ConstantsDoc.METHOD_PROFILE_PREVIEW)
    public ResponseEntity<Object> getPreviewProfile(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable() String jcrUUID) {
        return new ResponseEntity<>(service.getPreviewProfile(jcrUUID), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ROLE_PREVIEW}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/role/preview/{jcrUUID}")
    @Operation(description = ConstantsDoc.METHOD_ROLE_PREVIEW)
    public ResponseEntity<Object> getPreviewRole(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable() String jcrUUID) {
        return new ResponseEntity<>(service.getPreviewRole(jcrUUID), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_COUNT_ORGANIZATION}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/count/")
    @Operation(description = ConstantsDoc.METHOD_GET_COUNT_ORGANIZATION)
    @Transactional
    public ResponseEntity<Object> getCountOrganization() {
        return new ResponseEntity<>(service.getCountOrganization(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PASSWORD_EXPIRATION_DATE}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/user/passwordDevelop/expiration/date/")
    @Operation(description = ConstantsDoc.METHOD_GET_USER_PASSWORD_EXPIRATION_DATE)
    @Transactional
    public ResponseEntity<Object> getUserPasswordDevelopExpirationDate(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(service.getUserPasswordDevelopExpirationDate(jcrUUID), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_CHANGE_DEVELOPER_PASSWORD}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param password {@value ConstantsDoc#FIELD_PASSWORD}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/developer/password/")
    @Operation(description = ConstantsDoc.METHOD_ADMIN_CHANGE_DEVELOPER_PASSWORD)
    @Transactional
    public ResponseEntity<Object> changeDeveloperPassword(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String jcrUUID,
                                                     @Parameter(description = ConstantsDoc.FIELD_PASSWORD) @RequestHeader(required = false) String password) {
        return new ResponseEntity<>(service.changeDeveloperPassword(jcrUUID, password), HttpStatus.OK);
    }

}
