package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.RoleDefinitionAdmin;
import it.hndigee.zoon.user.manager.model.RoleDefinitionAdminConfigMenu;
import it.hndigee.zoon.user.manager.model.dto.InfoRoleDefinitionAdminDTO;
import it.hndigee.zoon.user.manager.model.dto.UpdateRoleDefinitionAdminDTO;
import it.hndigee.zoon.user.manager.repository.RoleDefinitionAdminConfigMenuRepository;
import it.hndigee.zoon.user.manager.repository.RoleDefinitionAdminRepository;
import it.hndigee.zoon.user.manager.utils.*;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@value ConstantsDoc#CLASS_ROLE_DEFINITION_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class RoleDefinitionAdminServiceImpl implements RoleDefinitionAdminService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     * @param repository   {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public RoleDefinitionAdminServiceImpl(RestTemplateB2B restTemplate, RoleDefinitionAdminRepository repository, RoleDefinitionAdminConfigMenuRepository roleDefinitionAdminConfigMenuRepository) {
        this.restTemplate = restTemplate;
        this.repository = repository;
        this.roleDefinitionAdminConfigMenuRepository = roleDefinitionAdminConfigMenuRepository;
    }

    private final RestTemplateB2B restTemplate;

    private final RoleDefinitionAdminRepository repository;

    private final RoleDefinitionAdminConfigMenuRepository roleDefinitionAdminConfigMenuRepository;

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return UserProfile
     */
    @Override
    public RoleDefinitionAdmin getByJcrUUIDAndIdOrganization(String jcrUUID, Long idOrganization) {
        return repository.getByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
    }

    @Override
    public InfoRoleDefinitionAdminDTO getInfoByJcrUUID(String jcrUUID) {
        Long idOrganization = RequestContext.getContext().getFrameworkServerConfig().getIdOrganization();
        RoleDefinitionAdmin roleDefinitionAdmin = repository.getByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
        if (roleDefinitionAdmin == null) {
            throw new NotFoundException();
        }
        return getInfo(roleDefinitionAdmin);
    }

    @Override
    public InfoRoleDefinitionAdminDTO getInfoById(Long id) {
        RoleDefinitionAdmin roleDefinitionAdmin = repository.getOne(id);
        return getInfo(roleDefinitionAdmin);
    }

    private InfoRoleDefinitionAdminDTO getInfo(RoleDefinitionAdmin roleDefinitionAdmin) {
        if (roleDefinitionAdmin == null) {
            throw new NotFoundException();
        }
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, roleDefinitionAdmin.getJcrUUID());
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ROLE_DEFINITION_ADMIN_INFO, new HttpHeaders(), null, queryParams, InfoRoleDefinitionAdminDTO.class);
    }

    @Override
    @Transactional
    public RoleDefinitionAdmin save(Long idOrganization, String syncSession, UpdateRoleDefinitionAdminDTO updateRoleDefinitionAdminDTO) {
        RoleDefinitionAdmin roleDefinitionAdmin = repository.getByJcrUUIDEqualsAndIdOrganizationEquals(updateRoleDefinitionAdminDTO.getJcrUUID(), idOrganization);
        if (roleDefinitionAdmin == null) {
            roleDefinitionAdmin = new RoleDefinitionAdmin();
        }
        roleDefinitionAdmin.setJcrUUID(updateRoleDefinitionAdminDTO.getJcrUUID());
        roleDefinitionAdmin.setIdOrganization(idOrganization);
        roleDefinitionAdmin.setSyncSession(syncSession);
        return repository.save(roleDefinitionAdmin);
    }

    @Override
    @Transactional
    public Boolean delete(String jcrUUID, Long idOrganization) {
        RoleDefinitionAdmin roleDefinitionAdmin = repository.getByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
        if (roleDefinitionAdmin == null) {
            throw new NotFoundException();
        }
        return delete(roleDefinitionAdmin);
    }

    private Boolean deleteAll(List<RoleDefinitionAdmin> roleDefinitionAdminList) {
        Boolean response = Boolean.TRUE;
        for (RoleDefinitionAdmin roleDefinitionAdmin : roleDefinitionAdminList) {
            response = response && delete(roleDefinitionAdmin);
        }
        return response;
    }

    private Boolean delete(RoleDefinitionAdmin roleDefinitionAdmin) {
        List<RoleDefinitionAdminConfigMenu> roleDefinitionAdminConfigMenuList = roleDefinitionAdminConfigMenuRepository.getAllByIdRoleDefinitionAdminEquals(roleDefinitionAdmin.getId());
        roleDefinitionAdminConfigMenuRepository.deleteAll(roleDefinitionAdminConfigMenuList);
        repository.delete(roleDefinitionAdmin);
        return Boolean.TRUE;
    }

    @Override
    @Transactional
    public Boolean sync(String tokenAdmin, Long idOrganization) {
        String syncSession = new Timestamp(new Date().getTime()).toString();
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(Constants.HEADER_TOKEN.getValue(), tokenAdmin);
        UpdateRoleDefinitionAdminDTO[] updateRoleDefinitionAdminDTOArray = restTemplate.getForObject(ConstantsUrl.Framework.GET_ROLE_DEFINITION_ADMIN_FOR_SYNC, requestHeaders, UpdateRoleDefinitionAdminDTO[].class);
        if (updateRoleDefinitionAdminDTOArray != null) {
            for (UpdateRoleDefinitionAdminDTO updateRoleDefinitionDTO : updateRoleDefinitionAdminDTOArray) {
                save(idOrganization, syncSession, updateRoleDefinitionDTO);

            }
        }
        List<RoleDefinitionAdmin> roleDefinitionAdminList = repository.getAllByIdOrganizationEqualsAndSyncSessionNot(idOrganization, syncSession);
        return deleteAll(roleDefinitionAdminList);
    }
}
