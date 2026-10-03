package it.csa.sinergia.core.services;

import it.csa.sinergia.core.utils.ConstantsDoc;
import it.csa.sinergia.core.utils.ConstantsParameters;
import it.csa.sinergia.core.utils.ConstantsUrl;
import it.csa.sinergia.core.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#CLASS_SYNC}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class JcrSyncServiceImpl implements JcrSyncService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate  {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public JcrSyncServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public Object syncEntitiesConfig(Boolean activeSyncOrganization, Boolean activeSyncWidgets, Boolean activeSyncEntity) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ACTIVE_SYNC_ORGANIZATION, String.valueOf(activeSyncOrganization));
        requestHeaders.set(ConstantsParameters.ACTIVE_SYNC_WIDGETS, String.valueOf(activeSyncWidgets));
        requestHeaders.set(ConstantsParameters.ACTIVE_SYNC_ENTITY, String.valueOf(activeSyncEntity));
        return restTemplate.putForObject(ConstantsUrl.Entity.SYNC_ENTITY, null, requestHeaders, Object.class);
    }

    @Override
    public Object saveUsers(Object objectDTO) {
        return restTemplate.putForObject(ConstantsUrl.UserManager.SYNC_SAVE_USERS, objectDTO, new HttpHeaders(), Object.class);
    }

    @Override
    public Object saveProfiles(Object objectDTO) {
        return restTemplate.putForObject(ConstantsUrl.UserManager.SYNC_SAVE_PROFILES, objectDTO, new HttpHeaders(), Object.class);
    }

    @Override
    public Object saveGroups(Object objectDTO) {
        return restTemplate.putForObject(ConstantsUrl.UserManager.SYNC_SAVE_GROUPS, objectDTO, new HttpHeaders(), Object.class);
    }

    @Override
    public Object saveRoles(Object objectDTO) {
        return restTemplate.putForObject(ConstantsUrl.UserManager.SYNC_SAVE_ROLES, objectDTO, new HttpHeaders(), Object.class);
    }

    @Override
    public Object saveRoleDefinitions(Object objectDTO) {
        return restTemplate.putForObject(ConstantsUrl.UserManager.SYNC_SAVE_ROLE_DEFINITIONS, objectDTO, new HttpHeaders(), Object.class);
    }

    @Override
    public Object saveRoleDefinitionAdmin(Object objectDTO) {
        return restTemplate.putForObject(ConstantsUrl.UserManager.SYNC_SAVE_ROLE_DEFINITION_ADMIN, objectDTO, new HttpHeaders(), Object.class);
    }

    @Override
    public Object deleteUsers(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.deleteForObject(ConstantsUrl.UserManager.SYNC_DELETE_USERS, requestHeaders, Object.class);
    }

    @Override
    public Object deleteProfiles(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.deleteForObject(ConstantsUrl.UserManager.SYNC_DELETE_PROFILES, requestHeaders, Object.class);
    }

    @Override
    public Object deleteGroups(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.deleteForObject(ConstantsUrl.UserManager.SYNC_DELETE_GROUPS, requestHeaders, Object.class);
    }

    @Override
    public Object deleteRoles(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.deleteForObject(ConstantsUrl.UserManager.SYNC_DELETE_ROLES, requestHeaders, Object.class);
    }

    @Override
    public Object deleteRoleDefinitions(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.deleteForObject(ConstantsUrl.UserManager.SYNC_DELETE_ROLE_DEFINITIONS, requestHeaders, Object.class);
    }

    @Override
    public Object deleteRoleDefinitionAdmin(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.deleteForObject(ConstantsUrl.UserManager.SYNC_DELETE_ROLE_DEFINITION_ADMIN, requestHeaders, Object.class);
    }

    @Override
    public Object syncOrganization() {
        return restTemplate.putForObject(ConstantsUrl.UserManager.SYNC_ORGANIZATION, null, new HttpHeaders(), Object.class);
    }

}
