package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.Organization;
import it.hndigee.zoon.user.manager.model.dto.RoleDefinitionAdminDTO;
import it.hndigee.zoon.user.manager.model.dto.RoleDefinitionAdminUpdateDTO;
import it.hndigee.zoon.user.manager.repository.OrganizationRepository;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsParameters;
import it.hndigee.zoon.user.manager.utils.ConstantsUrl;
import it.hndigee.zoon.user.manager.utils.RestTemplateB2B;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_ORGANIZATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class OrganizationServiceImpl implements OrganizationService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     * @param repository   {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public OrganizationServiceImpl(RestTemplateB2B restTemplate, OrganizationRepository repository, ConfigMenuAdminService configMenuAdminService) {
        this.restTemplate = restTemplate;
        this.repository = repository;
        this.configMenuAdminService = configMenuAdminService;
    }

    private final RestTemplateB2B restTemplate;

    private final OrganizationRepository repository;

    private final ConfigMenuAdminService configMenuAdminService;

    @Override
    public Organization saveLogo(Organization objectBean, MultipartFile file) throws IOException {
        // Registro l'immagine in String Base64
        byte[] logo = this.resizeLogo(file.getBytes(), FilenameUtils.getExtension(file.getOriginalFilename()));
        objectBean.setFileLogo(new String(Base64.getEncoder().encode(logo)));
        objectBean = repository.save(objectBean);
        return objectBean;
    }

    @Override
    public Organization deleteLogo(Organization objectBean) {
        // Registro l'immagine in String Base64
        objectBean.setFileLogo(null);
        objectBean = repository.save(objectBean);
        return objectBean;
    }

    @Override
    public String getLogo(Organization objectBean) {
        return objectBean.getFileLogo();
    }

    private byte[] resizeLogo(byte[] content, String contentType) throws IOException {
        byte[] imageInByte;
        BufferedImage bufferedImage = ImageIO.read(new ByteArrayInputStream(content));
        int type = (bufferedImage.getTransparency() == Transparency.OPAQUE) ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB;
        BufferedImage bufferedImageResized = bufferedImage;
        int width = ConstantsParameters.LOGO_WIDTH;
        int height = ConstantsParameters.LOGO_HEIGHT;
        BufferedImage bufferedImageTemp = new BufferedImage(width, height, type);
        Graphics2D g2 = bufferedImageTemp.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(bufferedImageResized, 0, 0, width, height, null);
        g2.dispose();
        bufferedImageResized = bufferedImageTemp;
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        ImageIO.write(bufferedImageResized, contentType, outputStream);
        imageInByte = outputStream.toByteArray();
        return imageInByte;
    }

    @Override
    public Object getCount(String searchId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("searchId", searchId);
        return restTemplate.getForObject(ConstantsUrl.Framework.COUNT_QUERY, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getRoleDefinition(String jcrUUID) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ROLE_DEFINITION, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object createRoleDefinition(Object roleDefinition) {
        return restTemplate.postForObject(ConstantsUrl.Framework.POST_ROLE_DEFINITION, roleDefinition, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateRoleDefinition(String jcrUUID, Object roleDefinition) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.putForObject(ConstantsUrl.Framework.PUT_ROLE_DEFINITION, roleDefinition, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public RoleDefinitionAdminDTO getRoleDefinitionAdmin(String jcrUUID) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        RoleDefinitionAdminDTO roleDefinitionAdminDTO = restTemplate.getForObject(ConstantsUrl.Framework.GET_ROLE_DEFINITION_ADMIN, new HttpHeaders(), null, queryParams, RoleDefinitionAdminDTO.class);
        return addMenuToRoleDefinitionAdminDTO(roleDefinitionAdminDTO);
    }

    @Override
    public Object createRoleDefinitionAdmin(RoleDefinitionAdminUpdateDTO roleDefinitionAdminUpdateDTO) {
        RoleDefinitionAdminDTO roleDefinitionAdminDTO = restTemplate.postForObject(ConstantsUrl.Framework.POST_ROLE_DEFINITION_ADMIN, roleDefinitionAdminUpdateDTO, new HttpHeaders(), RoleDefinitionAdminDTO.class);
        configMenuAdminService.updateMenuEnabledByIdRoleDefinition(roleDefinitionAdminDTO.getJcrUUID(), RequestContext.getContext().getFrameworkServerConfig().getIdOrganization(), roleDefinitionAdminUpdateDTO.getMenuList());
        return addMenuToRoleDefinitionAdminDTO(roleDefinitionAdminDTO);
    }

    @Override
    public Object updateRoleDefinitionAdmin(String jcrUUID, RoleDefinitionAdminUpdateDTO roleDefinitionAdminUpdateDTO) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        RoleDefinitionAdminDTO roleDefinitionAdminDTO = restTemplate.putForObject(ConstantsUrl.Framework.PUT_ROLE_DEFINITION_ADMIN, roleDefinitionAdminUpdateDTO, new HttpHeaders(), null, queryParams, RoleDefinitionAdminDTO.class);
        configMenuAdminService.updateMenuEnabledByIdRoleDefinition(roleDefinitionAdminDTO.getJcrUUID(), RequestContext.getContext().getFrameworkServerConfig().getIdOrganization(), roleDefinitionAdminUpdateDTO.getMenuList());
        return addMenuToRoleDefinitionAdminDTO(roleDefinitionAdminDTO);
    }

    private RoleDefinitionAdminDTO addMenuToRoleDefinitionAdminDTO(RoleDefinitionAdminDTO roleDefinitionAdminDTO) {
        roleDefinitionAdminDTO.setMenuList(configMenuAdminService.getAllIdMenuEnabledByIdRoleDefinitionAdmin(roleDefinitionAdminDTO.getJcrUUID(), RequestContext.getContext().getFrameworkServerConfig().getIdOrganization()));
        return roleDefinitionAdminDTO;
    }

    @Override
    public Object getOrganigramma() {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ORGANIGRAMMA, new HttpHeaders(), Object.class);
    }

    @Override
    public Object searchRolesForProfile(String search) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("charactersToSearch", search);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ORGANIZATION_SEARCH_ROLES, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getUserPasswordExpirationDate(String jcrUUID) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_USER_PASSWORD_EXPIRATION_DATE, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object changeUserPassword(String jcrUUID, String password, String expired) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        queryParams.put("password", password);
        queryParams.put("expired", Boolean.valueOf(expired));
        return restTemplate.putForObject(ConstantsUrl.Framework.CHANGE_USER_PASSWORD, null, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getUser(String jcrUUID) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_USER, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object createUser(Object user) {
        return restTemplate.postForObject(ConstantsUrl.Framework.POST_USER, user, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateUser(String jcrUUID, Object user) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.putForObject(ConstantsUrl.Framework.PUT_USER, user, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getUserRole(String jcrUUID) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ORGANIZATION_USER_ROLES, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getRole(String jcrUUID) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ROLE, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object createRole(Object role) {
        return restTemplate.postForObject(ConstantsUrl.Framework.POST_ROLE, role, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateRole(String jcrUUID, Object role) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.putForObject(ConstantsUrl.Framework.PUT_ROLE, role, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getGroup(String jcrUUID) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_GROUP, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object createGroup(Object group) {
        return restTemplate.postForObject(ConstantsUrl.Framework.POST_GROUP, group, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateGroup(String jcrUUID, Object group) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.putForObject(ConstantsUrl.Framework.PUT_GROUP, group, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getGroupContainer(String jcrUUID, String search) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        queryParams.put("charactersToSearch", search);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_GROUP_CONTAINER, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getProfile(String jcrUUID) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_PROFILE, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object createProfile(Object profile) {
        return restTemplate.postForObject(ConstantsUrl.Framework.POST_PROFILE, profile, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateProfile(String jcrUUID, Object profile) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.putForObject(ConstantsUrl.Framework.PUT_PROFILE, profile, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object executeQueryEntityType(String entityType, String search) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("entityType", entityType);
        queryParams.put("charactersToSearch", search);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_WEAKREFERENCE_ENTITY_TYPE, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getPreviewGroupOrOrganization(String jcrUUID) {
        Map<String, Object> pathParams = new HashMap<>();
        pathParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_GROUP_PREVIEW, new HttpHeaders(), pathParams, null, Object.class);
    }

    @Override
    public Object getPreviewProfile(String jcrUUID) {
        Map<String, Object> pathParams = new HashMap<>();
        pathParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_PROFILE_PREVIEW, new HttpHeaders(), pathParams, null, Object.class);
    }

    @Override
    public Object getPreviewRole(String jcrUUID) {
        Map<String, Object> pathParams = new HashMap<>();
        pathParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ROLE_PREVIEW, new HttpHeaders(), pathParams, null, Object.class);
    }

    @Override
    public Object getCountOrganization() {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_COUNT_ORGANIZATION, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getUserPasswordDevelopExpirationDate(String jcrUUID) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_USER_PASSWORD_DEVELOP_EXPIRATION_DATE, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object changeDeveloperPassword(String jcrUUID, String password) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        queryParams.put("password", password);
        return restTemplate.putForObject(ConstantsUrl.Framework.CHANGE_DEVELOPER_PASSWORD, null, new HttpHeaders(), null, queryParams, Object.class);
    }
}
