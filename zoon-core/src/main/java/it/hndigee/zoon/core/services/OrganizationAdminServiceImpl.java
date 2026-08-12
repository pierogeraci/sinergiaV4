package it.hndigee.zoon.core.services;

import it.hndigee.zoon.core.utils.*;
import it.hndigee.zoon.zoon_utils.exceptions.TechnicalException;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@value ConstantsDoc#CLASS_ORGANIZATION_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class OrganizationAdminServiceImpl implements OrganizationAdminService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     * @param emailService {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public OrganizationAdminServiceImpl(RestTemplateB2B restTemplate, EmailService emailService) {
        this.restTemplate = restTemplate;
        this.emailService = emailService;
    }

    private final RestTemplateB2B restTemplate;

    private final EmailService emailService;

    @Override
    public Object findPagedItemsByFilters(String limit, String orderBy, String type, Object search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.LIMIT, limit);
        requestHeaders.set(ConstantsParameters.ORDER_BY, orderBy);
        requestHeaders.set(ConstantsParameters.TYPE, type);
        return restTemplate.postForObject(ConstantsUrl.UserManager.POST_ORGANIZATION_QUERY, search, requestHeaders, Object.class);
    }

    @Override
    public Object deleteQuery(String searchId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.SEARCH_ID, searchId);
        return restTemplate.deleteForObject(ConstantsUrl.UserManager.DELETE_ORGANIZATION_QUERY, requestHeaders, Object.class);
    }

    @Override
    public Object getPage(String searchId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.SEARCH_ID, searchId);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ORGANIZATION_QUERY_NEXT_PAGE, requestHeaders, Object.class);
    }

    @Override
    public Object getCount(String searchId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.SEARCH_ID, searchId);
        return restTemplate.getForObject(ConstantsUrl.UserManager.COUNT_ORGANIZATION_QUERY, requestHeaders, Object.class);
    }

    @Override
    public Object getRoleDefinition(String itemId) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ORGANIZATION_ROLE_DEFINITION, httpHeaders, Object.class);
    }

    @Override
    public Object createRoleDefinition(Object roleDefinition) {
        return restTemplate.postForObject(ConstantsUrl.UserManager.POST_ORGANIZATION_ROLE_DEFINITION, roleDefinition, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateRoleDefinition(String itemId, Object roleDefinition) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.putForObject(ConstantsUrl.UserManager.PUT_ORGANIZATION_ROLE_DEFINITION, roleDefinition, httpHeaders, Object.class);
    }

    @Override
    public Object getRoleDefinitionAdmin(String itemId) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ORGANIZATION_ROLE_DEFINITION_ADMIN, httpHeaders, Object.class);
    }

    @Override
    public Object createRoleDefinitionAdmin(Object roleDefinitionAdmin) {
        return restTemplate.postForObject(ConstantsUrl.UserManager.POST_ORGANIZATION_ROLE_DEFINITION_ADMIN, roleDefinitionAdmin, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateRoleDefinitionAdmin(String itemId, Object roleDefinitionAdmin) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.putForObject(ConstantsUrl.UserManager.PUT_ORGANIZATION_ROLE_DEFINITION_ADMIN, roleDefinitionAdmin, httpHeaders, Object.class);
    }

    @Override
    public Object getOrganigramma() {
        HttpHeaders httpHeaders = new HttpHeaders();
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ADMIN_ORGANIGRAMMA, httpHeaders, Object.class);
    }

    @Override
    public Object getHierarchy(String itemId) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ADMIN_HIERARCHY, httpHeaders, Object.class);
    }

    @Override
    public Object getUser(String itemId) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ORGANIZATION_USER, httpHeaders, Object.class);
    }

    @Override
    public Object createUser(Object user) {
        return restTemplate.postForObject(ConstantsUrl.UserManager.POST_ORGANIZATION_USER, user, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateUser(String itemId, Object user) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.putForObject(ConstantsUrl.UserManager.PUT_ORGANIZATION_USER, user, httpHeaders, Object.class);
    }

    @Override
    public Object getUserRole(String itemId) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ORGANIZATION_USER_ROLE_INFO, httpHeaders, Object.class);
    }

    @Override
    public Object searchRolesForProfile(String search) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.SEARCH, search);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ORGANIZATION_USER_ROLE_SEARCH, httpHeaders, Object.class);
    }

    @Override
    public Object executeQueryWeakreference(String entityType, String propertyName, String limit, String search) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ENTITY_TYPE, entityType);
        httpHeaders.add(ConstantsParameters.PROPERTY_NAME, propertyName);
        httpHeaders.add(ConstantsParameters.LIMIT, limit);
        httpHeaders.add(ConstantsParameters.SEARCH, search);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ORGANIZATION_SEARCH_WEAKREFERENCE, httpHeaders, Object.class);
    }

    @Override
    public Object getUserPasswordExpirationDate(String itemId) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_USER_PASSWORD_EXPIRATION_DATE, httpHeaders, Object.class);
    }

    @Override
    public Object changeUserPassword(String itemId, String password, String expired) {
        LinkedHashMap<String, String> responseUserManager = changePassword(itemId, password, expired);
        LinkedHashMap<String, String> response = new LinkedHashMap<>();
        response.put("expirationDate", responseUserManager.get("expirationDate"));
        response.put("password", responseUserManager.get("password"));
        return response;
    }

    @Override
    public Object changeUserPasswordEmail(String baseUrl, String itemId, String password, String expired) {
        LinkedHashMap<String, String> responseUserManager = changePassword(itemId, password, expired);
        Map<String, Object> mailData = new HashMap<>();
        mailData.put("username", responseUserManager.get("username"));
        mailData.put("password", responseUserManager.get("password"));
        mailData.put("baseUrl", Utils.getBaseUrl(baseUrl));
        // TODO lingua
        Boolean responseEmail = emailService.sendMailUser(RequestContext.getContext().getFrameworkServerConfig().getIdOrganization(), responseUserManager.get("email"), "it", ConstantsParameters.TEMPLATE_ADMIN_CHANGE_PASSWORD, mailData);
        if (!responseEmail) {
            throw new TechnicalException();
        }
        LinkedHashMap<String, String> response = new LinkedHashMap<>();
        response.put("expirationDate", responseUserManager.get("expirationDate"));
        return response;
    }

    private LinkedHashMap<String, String> changePassword(String itemId, String password, String expired) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        httpHeaders.add(ConstantsParameters.PASSWORD, password);
        httpHeaders.add(ConstantsParameters.EXPIRED, expired);
        return (LinkedHashMap<String, String>) restTemplate.putForObject(ConstantsUrl.UserManager.PUT_ADMIN_USER_CHANGE_PASSWORD, null, httpHeaders, LinkedHashMap.class);
    }

    @Override
    public Object getRole(String itemId) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ORGANIZATION_ROLE, httpHeaders, Object.class);
    }

    @Override
    public Object createRole(Object role) {
        return restTemplate.postForObject(ConstantsUrl.UserManager.POST_ORGANIZATION_ROLE, role, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateRole(String itemId, Object role) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.putForObject(ConstantsUrl.UserManager.PUT_ORGANIZATION_ROLE, role, httpHeaders, Object.class);
    }

    @Override
    public Object getGroup(String itemId) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ORGANIZATION_GROUP, httpHeaders, Object.class);
    }

    @Override
    public Object createGroup(Object group) {
        return restTemplate.postForObject(ConstantsUrl.UserManager.POST_ORGANIZATION_GROUP, group, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateGroup(String itemId, Object group) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.putForObject(ConstantsUrl.UserManager.PUT_ORGANIZATION_GROUP, group, httpHeaders, Object.class);
    }

    @Override
    public Object getGroupContainer(String itemId, String search) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        httpHeaders.add(ConstantsParameters.SEARCH, search);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ORGANIZATION_GROUP_CONTAINER, httpHeaders, Object.class);
    }

    @Override
    public Object getProfile(String itemId) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ORGANIZATION_PROFILE, httpHeaders, Object.class);
    }

    @Override
    public Object createProfile(Object profile) {
        return restTemplate.postForObject(ConstantsUrl.UserManager.POST_ORGANIZATION_PROFILE, profile, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateProfile(String itemId, Object profile) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.putForObject(ConstantsUrl.UserManager.PUT_ORGANIZATION_PROFILE, profile, httpHeaders, Object.class);
    }

    @Override
    public Object executeQueryEntityType(String entityType, String search) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ENTITY_TYPE, entityType);
        httpHeaders.add(ConstantsParameters.SEARCH, search);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ORGANIZATION_SEARCH_ENTITY_TYPE, httpHeaders, Object.class);
    }

}
