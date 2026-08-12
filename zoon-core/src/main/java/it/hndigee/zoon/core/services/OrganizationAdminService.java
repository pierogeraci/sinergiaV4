package it.hndigee.zoon.core.services;

import it.hndigee.zoon.core.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#CLASS_ORGANIZATION_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface OrganizationAdminService {

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_POST_QUERY}
     *
     * @param limit   {@value ConstantsDoc#FIELD_LIMIT}
     * @param orderBy {@value ConstantsDoc#FIELD_ORDER_BY}
     * @param type    {@value ConstantsDoc#FIELD_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#FIELD_FILTERS}
     * @return Object
     */
    Object findPagedItemsByFilters(String limit, String orderBy, String type, Object search);

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_DELETE_QUERY}
     *
     * @param searchId {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @return Object
     */
    Object deleteQuery(String searchId);

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_GET_NEXT_PAGE_QUERY}
     *
     * @param searchId {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @return Object
     */
    Object getPage(String searchId);

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_COUNT_QUERY}
     *
     * @param searchId {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @return Object
     */
    Object getCount(String searchId);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_ROLE_DEFINITION}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ROLE_DEFINITION_JCR_UUID}
     * @return Object
     */
    Object getRoleDefinition(String itemId);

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
     * @param itemId        {@value ConstantsDoc#FIELD_ROLE_DEFINITION_JCR_UUID}
     * @param roleDefinition {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object updateRoleDefinition(String itemId, Object roleDefinition);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_ROLE_DEFINITION_ADMIN}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ROLE_DEFINITION_ADMIN_JCR_UUID}
     * @return Object
     */
    Object getRoleDefinitionAdmin(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_POST_ORGANIZATION_ROLE_DEFINITION_ADMIN}
     *
     * @param roleDefinitionAdmin {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object createRoleDefinitionAdmin(Object roleDefinitionAdmin);

    /**
     * {@value ConstantsDoc#METHOD_PUT_ORGANIZATION_ROLE_DEFINITION_ADMIN}
     *
     * @param itemId             {@value ConstantsDoc#FIELD_ROLE_DEFINITION_ADMIN_JCR_UUID}
     * @param roleDefinitionAdmin {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object updateRoleDefinitionAdmin(String itemId, Object roleDefinitionAdmin);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIGRAMMA}
     *
     * @return Object
     */
    Object getOrganigramma();

    /**
     * {@value ConstantsDoc#METHOD_GET_ADMIN_ORGANIZATION_HIERARCHY}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ORGANIZATION_JCR_UUID}
     * @return Object
     */
    Object getHierarchy(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_USER}
     *
     * @param itemId {@value ConstantsDoc#FIELD_USER_JCR_UUID}
     * @return Object
     */
    Object getUser(String itemId);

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
     * @param itemId {@value ConstantsDoc#FIELD_USER_JCR_UUID}
     * @param user    {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object updateUser(String itemId, Object user);

    /**
     * {@value ConstantsDoc#METHOD_ORGANIZATION_GET_USER_ROLE_INFO}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ROLE_JCR_UUID}
     * @return Object
     */
    Object getUserRole(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_ROLES_SEARCH}
     *
     * @param search {@value ConstantsDoc#FIELD_FILTERS}
     * @return Object
     */
    Object searchRolesForProfile(String search);

    /**
     * {@value ConstantsDoc#METHOD_GET_SEARCH_WEAKREFERENCE}
     *
     * @param entityType   {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param limit        {@value ConstantsDoc#FIELD_LIMIT}
     * @param propertyName {@value ConstantsDoc#FIELD_PROPERTY_NAME}
     * @param search       {@value ConstantsDoc#FIELD_FILTERS}
     * @return Object
     */
    Object executeQueryWeakreference(String entityType, String propertyName, String limit, String search);

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PASSWORD_EXPIRATION_DATE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_USER_JCR_UUID}
     * @return Object
     */
    Object getUserPasswordExpirationDate(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_CHANGE_USER_PASSWORD}
     *
     * @param itemId  {@value ConstantsDoc#FIELD_USER_JCR_UUID}
     * @param password {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param expired  {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object changeUserPassword(String itemId, String password, String expired);

    /**
     * {@value ConstantsDoc#METHOD_ADMIN_CHANGE_USER_PASSWORD_EMAIL}
     *
     * @param itemId  {@value ConstantsDoc#FIELD_USER_JCR_UUID}
     * @param password {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param expired  {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object changeUserPasswordEmail(String baseUrl, String itemId, String password, String expired);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_ROLE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ROLE_JCR_UUID}
     * @return Object
     */
    Object getRole(String itemId);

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
     * @param itemId {@value ConstantsDoc#FIELD_ROLE_JCR_UUID}
     * @param role    {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object updateRole(String itemId, Object role);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_GROUP}
     *
     * @param itemId {@value ConstantsDoc#FIELD_GROUP_JCR_UUID}
     * @return Object
     */
    Object getGroup(String itemId);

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
     * @param itemId {@value ConstantsDoc#FIELD_GROUP_JCR_UUID}
     * @param group   {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object updateGroup(String itemId, Object group);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_GROUP_CONTAINERS}
     *
     * @param itemId {@value ConstantsDoc#FIELD_GROUP_JCR_UUID}
     * @param search  {@value ConstantsDoc#FIELD_FILTERS}
     * @return Object
     */
    Object getGroupContainer(String itemId, String search);

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_PROFILE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID}
     * @return Object
     */
    Object getProfile(String itemId);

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
     * @param itemId {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID}
     * @param profile {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object updateProfile(String itemId, Object profile);

    /**
     * {@value ConstantsDoc#METHOD_GET_SEARCH_ENTITY_TYPE}
     *
     * @param entityType {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param search     {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Object
     */
    Object executeQueryEntityType(String entityType, String search);

}
