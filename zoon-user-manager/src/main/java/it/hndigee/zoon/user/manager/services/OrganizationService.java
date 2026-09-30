package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.Organization;
import it.hndigee.zoon.user.manager.model.dto.RoleDefinitionAdminDTO;
import it.hndigee.zoon.user.manager.model.dto.RoleDefinitionAdminUpdateDTO;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_ORGANIZATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface OrganizationService {

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param file       {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return Organization
     */
    Organization saveLogo(Organization objectBean, MultipartFile file) throws IOException;

    /**
     * {@value ConstantsDoc#DOC_DELETE_ORGANIZATION_LOGO}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Organization
     */
    Organization deleteLogo(Organization objectBean);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_LOGO}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Organization
     */
    String getLogo(Organization objectBean);

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_COUNT_QUERY}
     *
     * @param searchId {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object getCount(String searchId);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_ROLE_DEFINITION}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object getRoleDefinition(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_ROLE_DEFINITION}
     *
     * @param roleDefinition {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object createRoleDefinition(Object roleDefinition);

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_ROLE_DEFINITION}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param roleDefinition {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object updateRoleDefinition(String jcrUUID, Object roleDefinition);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_ROLE_DEFINITION_ADMIN}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    RoleDefinitionAdminDTO getRoleDefinitionAdmin(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_ROLE_DEFINITION_ADMIN}
     *
     * @param roleDefinitionAdminUpdateDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object createRoleDefinitionAdmin(RoleDefinitionAdminUpdateDTO roleDefinitionAdminUpdateDTO);

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_ROLE_DEFINITION_ADMIN}
     *
     * @param jcrUUID                      {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param roleDefinitionAdminUpdateDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object updateRoleDefinitionAdmin(String jcrUUID, RoleDefinitionAdminUpdateDTO roleDefinitionAdminUpdateDTO);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIGRAMMA}
     *
     * @return Object
     */
    Object getOrganigramma();

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_USER}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object getUser(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_ROLES_SEARCH}
     *
     * @param search {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Object
     */
    Object searchRolesForProfile(String search);

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PASSWORD_EXPIRATION_DATE}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Object
     */
    Object getUserPasswordExpirationDate(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_CHANGE_USER_PASSWORD}
     *
     * @param jcrUUID  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param password {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param expired  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Object
     */
    Object changeUserPassword(String jcrUUID, String password, String expired);

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_USER}
     *
     * @param user {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object createUser(Object user);

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_USER}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param user    {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object updateUser(String jcrUUID, Object user);

    /**
     * {@value ConstantsDoc#METHOD_ORGANIZATION_GET_USER_ROLE_INFO}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object getUserRole(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_ROLE}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object getRole(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_ROLE}
     *
     * @param role {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object createRole(Object role);

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_ROLE}
     *
     * @param jcrUUID {@value ConstantsDoc#FIELD_ROLE_JCR_UUID}
     * @param role    {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object updateRole(String jcrUUID, Object role);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_GROUP}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object getGroup(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_GROUP}
     *
     * @param group {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object createGroup(Object group);

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_GROUP}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param group   {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object updateGroup(String jcrUUID, Object group);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_GROUP_CONTAINERS}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object getGroupContainer(String jcrUUID, String search);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_PROFILE}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object getProfile(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_PROFILE}
     *
     * @param profile {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object createProfile(Object profile);

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_PROFILE}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param profile {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object updateProfile(String jcrUUID, Object profile);

    /**
     * {@value ConstantsDoc#METHOD_GET_WEAKREFERENCE_ENTITY_TYPE}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param search     {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Object
     */
    Object executeQueryEntityType(String entityType, String search);

    /**
     * {@value ConstantsDoc#METHOD_GROUP_PREVIEW}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object getPreviewGroupOrOrganization(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_PROFILE_PREVIEW}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object getPreviewProfile(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_ROLE_PREVIEW}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object getPreviewRole(String jcrUUID);


    /**
     * {@value ConstantsDoc#METHOD_GET_COUNT_ORGANIZATION}
     *
     * @return ResponseEntity
     */
    Object getCountOrganization();

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PASSWORD_EXPIRATION_DATE}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Object
     */
    Object getUserPasswordDevelopExpirationDate(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_CHANGE_DEVELOPER_PASSWORD}
     *
     * @param jcrUUID  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param password {@value ConstantsDoc#FIELD_PASSWORD}
     * @return Object
     */
    Object changeDeveloperPassword(String jcrUUID, String password);
}
