package it.csa.sinergia.core.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.core.aop.annotations.TrackTime;
import it.csa.sinergia.core.services.OrganizationAdminService;
import it.csa.sinergia.core.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#CLASS_ORGANIZATION_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/admin/organization/")
@Tag(name = ConstantsDoc.CLASS_ORGANIZATION_ADMIN)
public class OrganizationAdminController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param organizationAdminService {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public OrganizationAdminController(OrganizationAdminService organizationAdminService) {
        this.organizationAdminService = organizationAdminService;
    }

    private final OrganizationAdminService organizationAdminService;

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_POST_QUERY}
     *
     * @param limit   {@value ConstantsDoc#FIELD_LIMIT}
     * @param orderBy {@value ConstantsDoc#FIELD_ORDER_BY}
     * @param type    {@value ConstantsDoc#FIELD_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#FIELD_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/search/paged/")
    @Operation(description = ConstantsDoc.METHOD_ADMIN_POST_QUERY)
    public ResponseEntity<Object> findPagedItemsByFilters(@Parameter(description = ConstantsDoc.FIELD_LIMIT, required = true) @RequestHeader() String limit,
                                                          @Parameter(description = ConstantsDoc.FIELD_ORDER_BY, required = true) @RequestHeader() String orderBy,
                                                          @Parameter(description = ConstantsDoc.FIELD_TYPE_ORDER, required = true) @RequestHeader() String type,
                                                          @Parameter(description = ConstantsDoc.FIELD_FILTERS, required = true) @RequestBody() Object search) {
        return new ResponseEntity<>(organizationAdminService.findPagedItemsByFilters(limit, orderBy, type, search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_DELETE_QUERY}
     *
     * @param searchId {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/search/paged/")
    @Operation(description = ConstantsDoc.METHOD_ADMIN_DELETE_QUERY)
    public ResponseEntity<Object> deleteQuery(@Parameter(description = ConstantsDoc.FIELD_SEARCH_ID, required = true) @RequestHeader() String searchId) {
        return new ResponseEntity<>(organizationAdminService.deleteQuery(searchId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_GET_NEXT_PAGE_QUERY}
     *
     * @param searchId {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/search/paged/")
    @Operation(description = ConstantsDoc.METHOD_ADMIN_GET_NEXT_PAGE_QUERY)
    public ResponseEntity<Object> getPage(@Parameter(description = ConstantsDoc.FIELD_SEARCH_ID, required = true) @RequestHeader() String searchId) {
        return new ResponseEntity<>(organizationAdminService.getPage(searchId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_COUNT_QUERY}
     *
     * @param searchId {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/search/count/")
    @Operation(description = ConstantsDoc.METHOD_ADMIN_COUNT_QUERY)
    public ResponseEntity<Object> getCount(@Parameter(description = ConstantsDoc.FIELD_SEARCH_ID, required = true) @RequestHeader() String searchId) {
        return new ResponseEntity<>(organizationAdminService.getCount(searchId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_ROLE_DEFINITION}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ROLE_DEFINITION_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/roleDefinitions/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_ROLE_DEFINITION)
    @Transactional
    public ResponseEntity<Object> getRoleDefinition(@Parameter(description = ConstantsDoc.FIELD_ROLE_DEFINITION_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(organizationAdminService.getRoleDefinition(itemId), HttpStatus.OK);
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
    public ResponseEntity<Object> createRoleDefinition(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody() Object roleDefinition) {
        return new ResponseEntity<>(organizationAdminService.createRoleDefinition(roleDefinition), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_ROLE_DEFINITION}
     *
     * @param itemId        {@value ConstantsDoc#FIELD_ROLE_DEFINITION_JCR_UUID}
     * @param roleDefinition {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/roleDefinitions/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ORGANIZATION_ROLE_DEFINITION)
    @Transactional
    public ResponseEntity<Object> updateRoleDefinition(@Parameter(description = ConstantsDoc.FIELD_ROLE_DEFINITION_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                       @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody() Object roleDefinition) {
        return new ResponseEntity<>(organizationAdminService.updateRoleDefinition(itemId, roleDefinition), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_ROLE_DEFINITION_ADMIN}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ROLE_DEFINITION_ADMIN_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/roleDefinitionAdmin/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_ROLE_DEFINITION_ADMIN)
    @Transactional
    public ResponseEntity<Object> getRoleDefinitionAdmin(@Parameter(description = ConstantsDoc.FIELD_ROLE_DEFINITION_ADMIN_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(organizationAdminService.getRoleDefinitionAdmin(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_ROLE_DEFINITION_ADMIN}
     *
     * @param roleDefinitionAdmin {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/roleDefinitionAdmin/")
    @Operation(description = ConstantsDoc.METHOD_POST_ORGANIZATION_ROLE_DEFINITION_ADMIN)
    @Transactional
    public ResponseEntity<Object> createRoleDefinitionAdmin(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody() Object roleDefinitionAdmin) {
        return new ResponseEntity<>(organizationAdminService.createRoleDefinitionAdmin(roleDefinitionAdmin), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_ROLE_DEFINITION_ADMIN}
     *
     * @param itemId             {@value ConstantsDoc#FIELD_ROLE_DEFINITION_ADMIN_JCR_UUID}
     * @param roleDefinitionAdmin {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/roleDefinitionAdmin/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ORGANIZATION_ROLE_DEFINITION_ADMIN)
    @Transactional
    public ResponseEntity<Object> updateRoleDefinitionAdmin(@Parameter(description = ConstantsDoc.FIELD_ROLE_DEFINITION_ADMIN_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                            @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody() Object roleDefinitionAdmin) {
        return new ResponseEntity<>(organizationAdminService.updateRoleDefinitionAdmin(itemId, roleDefinitionAdmin), HttpStatus.OK);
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
        return new ResponseEntity<>(organizationAdminService.getOrganigramma(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ADMIN_ORGANIZATION_HIERARCHY}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ORGANIZATION_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/")
    @Operation(description = ConstantsDoc.METHOD_GET_ADMIN_ORGANIZATION_HIERARCHY)
    @Transactional
    public ResponseEntity<Object> getHierarchy(@Parameter(description = ConstantsDoc.FIELD_ORGANIZATION_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(organizationAdminService.getHierarchy(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_USER}
     *
     * @param itemId {@value ConstantsDoc#FIELD_USER_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/user/")
    @Operation(description = ConstantsDoc.FIELD_USER_JCR_UUID)
    @Transactional
    public ResponseEntity<Object> getUser(@Parameter(description = ConstantsDoc.FIELD_USER_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(organizationAdminService.getUser(itemId), HttpStatus.OK);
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
    public ResponseEntity<Object> createUser(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody() Object user) {
        return new ResponseEntity<>(organizationAdminService.createUser(user), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_USER}
     *
     * @param itemId {@value ConstantsDoc#FIELD_USER_JCR_UUID}
     * @param user    {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/user/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ORGANIZATION_USER)
    @Transactional
    public ResponseEntity<Object> updateUser(@Parameter(description = ConstantsDoc.FIELD_USER_JCR_UUID, required = true) @RequestHeader() String itemId,
                                             @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody() Object user) {
        return new ResponseEntity<>(organizationAdminService.updateUser(itemId, user), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ORGANIZATION_GET_USER_ROLE_INFO}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ROLE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    // TODO aggiungere slash finale
    @GetMapping(value = "/user/role")
    @Operation(description = ConstantsDoc.METHOD_ORGANIZATION_GET_USER_ROLE_INFO)
    @Transactional
    public ResponseEntity<Object> getUserRole(@Parameter(description = ConstantsDoc.FIELD_ROLE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(organizationAdminService.getUserRole(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_ROLES_SEARCH}
     *
     * @param search {@value ConstantsDoc#FIELD_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/roles/search/")
    @Operation(description = ConstantsDoc.METHOD_GET_USER_ROLES_SEARCH)
    @Transactional
    public ResponseEntity<Object> searchRolesForProfile(@Parameter(description = ConstantsDoc.FIELD_FILTERS, required = true) @RequestHeader() String search) {
        return new ResponseEntity<>(organizationAdminService.searchRolesForProfile(search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_SEARCH_WEAKREFERENCE}
     *
     * @param entityType   {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param limit        {@value ConstantsDoc#FIELD_LIMIT}
     * @param propertyName {@value ConstantsDoc#FIELD_PROPERTY_NAME}
     * @param search       {@value ConstantsDoc#FIELD_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/search/weakreference/")
    @Operation(description = ConstantsDoc.METHOD_GET_SEARCH_WEAKREFERENCE)
    @Transactional
    public ResponseEntity<Object> executeQueryWeakreference(@Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                            @Parameter(description = ConstantsDoc.FIELD_LIMIT, required = true) @RequestHeader() String limit,
                                                            @Parameter(description = ConstantsDoc.FIELD_PROPERTY_NAME, required = true) @RequestHeader() String propertyName,
                                                            @Parameter(description = ConstantsDoc.FIELD_FILTERS, required = true) @RequestHeader() String search) {
        return new ResponseEntity<>(organizationAdminService.executeQueryWeakreference(entityType, propertyName, limit, search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_ROLE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ROLE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/role/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_ROLE)
    @Transactional
    public ResponseEntity<Object> getRole(@Parameter(description = ConstantsDoc.FIELD_ROLE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(organizationAdminService.getRole(itemId), HttpStatus.OK);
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
    public ResponseEntity<Object> createRole(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody() Object role) {
        return new ResponseEntity<>(organizationAdminService.createRole(role), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_ROLE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ROLE_JCR_UUID}
     * @param role    {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/role/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ORGANIZATION_ROLE)
    @Transactional
    public ResponseEntity<Object> updateRole(@Parameter(description = ConstantsDoc.FIELD_ROLE_JCR_UUID, required = true) @RequestHeader() String itemId,
                                             @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody() Object role) {
        return new ResponseEntity<>(organizationAdminService.updateRole(itemId, role), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_GROUP}
     *
     * @param itemId {@value ConstantsDoc#FIELD_GROUP_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/group/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_GROUP)
    @Transactional
    public ResponseEntity<Object> getGroup(@Parameter(description = ConstantsDoc.FIELD_GROUP_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(organizationAdminService.getGroup(itemId), HttpStatus.OK);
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
    public ResponseEntity<Object> createGroup(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody() Object group) {
        return new ResponseEntity<>(organizationAdminService.createGroup(group), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_GROUP}
     *
     * @param itemId {@value ConstantsDoc#FIELD_GROUP_JCR_UUID}
     * @param group   {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/group/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ORGANIZATION_GROUP)
    @Transactional
    public ResponseEntity<Object> updateGroup(@Parameter(description = ConstantsDoc.FIELD_GROUP_JCR_UUID, required = true) @RequestHeader() String itemId,
                                              @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody() Object group) {
        return new ResponseEntity<>(organizationAdminService.updateGroup(itemId, group), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_GROUP_CONTAINERS}
     *
     * @param itemId {@value ConstantsDoc#FIELD_GROUP_JCR_UUID}
     * @param search  {@value ConstantsDoc#FIELD_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/group/container/search/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_GROUP_CONTAINERS)
    @Transactional
    public ResponseEntity<Object> getGroupContainer(@Parameter(description = ConstantsDoc.FIELD_GROUP_JCR_UUID) @RequestHeader(required = false) String itemId,
                                                    @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String search) {
        return new ResponseEntity<>(organizationAdminService.getGroupContainer(itemId, search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_PROFILE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/profile/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_PROFILE)
    @Transactional
    public ResponseEntity<Object> getProfile(@Parameter(description = ConstantsDoc.FIELD_PROFILE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(organizationAdminService.getProfile(itemId), HttpStatus.OK);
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
    public ResponseEntity<Object> createProfile(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody() Object profile) {
        return new ResponseEntity<>(organizationAdminService.createProfile(profile), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_PROFILE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID}
     * @param profile {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/profile/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ORGANIZATION_PROFILE)
    @Transactional
    public ResponseEntity<Object> updateProfile(@Parameter(description = ConstantsDoc.FIELD_PROFILE_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody() Object profile) {
        return new ResponseEntity<>(organizationAdminService.updateProfile(itemId, profile), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_CHANGE_USER_PASSWORD}
     *
     * @param itemId {@value ConstantsDoc#FIELD_USER_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/user/password/")
    @Operation(description = ConstantsDoc.METHOD_ADMIN_CHANGE_USER_PASSWORD)
    @Transactional
    public ResponseEntity<Object> changeUserPassword(@Parameter(description = ConstantsDoc.FIELD_USER_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                     @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID) @RequestHeader(required = false) String password,
                                                     @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String expired) {
        return new ResponseEntity<>(organizationAdminService.changeUserPassword(itemId, password, expired), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_CHANGE_USER_PASSWORD_EMAIL}
     *
     * @param itemId {@value ConstantsDoc#FIELD_USER_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/user/password/email/")
    @Operation(description = ConstantsDoc.METHOD_ADMIN_CHANGE_USER_PASSWORD_EMAIL)
    @Transactional
    public ResponseEntity<Object> changeUserPasswordEmail(@Parameter(description = ConstantsDoc.FIELD_USER_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                          @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID) @RequestHeader(required = false) String password,
                                                          @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String baseUrl,
                                                          @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String expired) {
        return new ResponseEntity<>(organizationAdminService.changeUserPasswordEmail(baseUrl, itemId, password, expired), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PASSWORD_EXPIRATION_DATE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_USER_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/user/password/expiration/date/")
    @Operation(description = ConstantsDoc.METHOD_GET_USER_PASSWORD_EXPIRATION_DATE)
    @Transactional
    public ResponseEntity<Object> getUserPasswordExpirationDate(@Parameter(description = ConstantsDoc.FIELD_USER_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(organizationAdminService.getUserPasswordExpirationDate(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_SEARCH_ENTITY_TYPE}
     *
     * @param entityType {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param search     {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/search/entityType/")
    @Operation(description = ConstantsDoc.METHOD_GET_SEARCH_ENTITY_TYPE)
    @Transactional
    public ResponseEntity<Object> executeQueryEntityType(@Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                         @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String search) {
        return new ResponseEntity<>(organizationAdminService.executeQueryEntityType(entityType, search), HttpStatus.OK);
    }
}
