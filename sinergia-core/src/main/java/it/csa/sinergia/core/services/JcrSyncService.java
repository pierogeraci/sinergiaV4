package it.csa.sinergia.core.services;

import it.csa.sinergia.core.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#CLASS_SYNC}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface JcrSyncService {

    /**
     * {@value ConstantsDoc#METHOD_SYNC_ENTITIES}
     *
     * @param activeSyncOrganization {@value ConstantsDoc#FIELD_ACTIVE_SYNC_ORGANIZATION_ENTITY}
     * @param activeSyncWidgets      {@value ConstantsDoc#FIELD_ACTIVE_SYNC_WIDGET_ENTITY}
     * @param activeSyncEntity       {@value ConstantsDoc#FIELD_ACTIVE_SYNC_CLIENT_ENTITY}
     * @return LinkedHashMap
     */
    Object syncEntitiesConfig(Boolean activeSyncOrganization, Boolean activeSyncWidgets, Boolean activeSyncEntity);


    /**
     * {@value ConstantsDoc#METHOD_SYNC_SAVE_USER}
     *
     * @param objectDTO      {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object saveUsers(Object objectDTO);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_SAVE_PROFILE}
     *
     * @param objectDTO      {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object saveProfiles(Object objectDTO);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_SAVE_GROUP}
     *
     * @param objectDTO      {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object saveGroups(Object objectDTO);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_SAVE_ROLE}
     *
     * @param objectDTO      {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object saveRoles(Object objectDTO);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_SAVE_ROLE_DEFINITION}
     *
     * @param objectDTO      {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object saveRoleDefinitions(Object objectDTO);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_SAVE_ROLE_DEFINITION_ADMIN}
     *
     * @param objectDTO      {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object saveRoleDefinitionAdmin(Object objectDTO);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_DELETE_USER}
     *
     * @param itemId        {@value ConstantsDoc#FIELD_USER_JCR_UUID}
     * @return Object
     */
    Object deleteUsers(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_DELETE_PROFILE}
     *
     * @param itemId        {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID}
     * @return Object
     */
    Object deleteProfiles(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_DELETE_GROUP}
     *
     * @param itemId        {@value ConstantsDoc#FIELD_GROUP_JCR_UUID}
     * @return Object
     */
    Object deleteGroups(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_DELETE_ROLE}
     *
     * @param itemId        {@value ConstantsDoc#FIELD_ROLE_JCR_UUID}
     * @return Object
     */
    Object deleteRoles(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_DELETE_ROLE_DEFINITION}
     *
     * @param itemId        {@value ConstantsDoc#FIELD_ROLE_DEFINITION_JCR_UUID}
     * @return Object
     */
    Object deleteRoleDefinitions(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_DELETE_ROLE_DEFINITION_ADMIN}
     *
     * @param itemId        {@value ConstantsDoc#FIELD_ROLE_DEFINITION_ADMIN_JCR_UUID}
     * @return Object
     */
    Object deleteRoleDefinitionAdmin(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_ORGANIZATION}
     *
     * @return Object
     */
    Object syncOrganization();
}
