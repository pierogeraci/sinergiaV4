package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.Role;
import it.hndigee.zoon.user.manager.model.dto.InfoRoleDTO;
import it.hndigee.zoon.user.manager.model.dto.TokenContentDTO;
import it.hndigee.zoon.user.manager.model.dto.UpdateRoleDTO;
import it.hndigee.zoon.user.manager.repository.RoleRepository;
import it.hndigee.zoon.user.manager.utils.*;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.*;

/**
 * {@value ConstantsDoc#CLASS_ROLE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class RoleServiceImpl implements RoleService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param repository   {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public RoleServiceImpl(RoleRepository repository, RestTemplateB2B restTemplate) {
        this.repository = repository;
        this.restTemplate = restTemplate;
    }

    private final RoleRepository repository;

    private final RestTemplateB2B restTemplate;

    @Autowired
    private AppService appService;

    @Override
    public Role getByJcrUUIDAndIdOrganization(String jcrUUID, Long idOrganization) {
        return repository.getRoleByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
    }

    @Override
    @Transactional
    public Role save(Long idOrganization, String syncSession, UpdateRoleDTO updateRoleDTO) {
        Role role = repository.getRoleByJcrUUIDEqualsAndIdOrganizationEquals(updateRoleDTO.getJcrUUID(), idOrganization);
        if (role == null) {
            role = new Role();
        }
        role.setJcrUUID(updateRoleDTO.getJcrUUID());
        role.setIdOrganization(idOrganization);
        role.setSyncSession(syncSession);
        return repository.save(role);
    }

    @Override
    @Transactional
    public Boolean delete(String jcrUUID, Long idOrganization) {
        Role role = repository.getRoleByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
        if (role == null) {
            throw new NotFoundException();
        }
        return delete(role);
    }

    private Boolean delete(Role role) {
        Boolean response = appService.deleteRole(role);
        if (response) {
            repository.delete(role);
        }
        return response;
    }

    private Boolean deleteAll(List<Role> roleList) {
        Boolean response = Boolean.TRUE;
        for (Role role : roleList) {
            response = response && delete(role);
        }
        return response;
    }

    @Override
    public InfoRoleDTO getInfoById(Long id) {
        Role role = repository.getOne(id);
        return getInfo(role);
    }

    @Override
    public List<LinkedHashMap<String, Object>> getAvailableRole(String token) {
        TokenContentDTO tokenContentDTO = ProtectionUtils.decodeToken(token);
        List<Role> roleList = repository.getAllByIdOrganizationEquals(tokenContentDTO.getIdOrganization());
        List<LinkedHashMap<String, Object>> responseList = new ArrayList<>();
        for (Role role : roleList) {
            InfoRoleDTO infoRoleDTO = getInfo(role);
            LinkedHashMap<String, Object> response = new LinkedHashMap<>();
            response.put("key", role.getId());
            response.put("labelMultilingual", infoRoleDTO.getDescriptionMultilingual());
            responseList.add(response);
        }
        return responseList;
    }

    @Override
    @Transactional
    public Boolean sync(String tokenAdmin, Long idOrganization) {
        String syncSession = new Timestamp(new Date().getTime()).toString();
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(Constants.HEADER_TOKEN.getValue(), tokenAdmin);
        UpdateRoleDTO[] updateRoleDTOArray = restTemplate.getForObject(ConstantsUrl.Framework.GET_ROLES_FOR_SYNC, requestHeaders, UpdateRoleDTO[].class);

        if (updateRoleDTOArray != null) {
            for (UpdateRoleDTO updateRoleDTO : updateRoleDTOArray) {
                save(idOrganization, syncSession, updateRoleDTO);

            }
        }
        List<Role> roleList = repository.getAllByIdOrganizationEqualsAndSyncSessionNot(idOrganization, syncSession);
        return deleteAll(roleList);
    }

    private InfoRoleDTO getInfo(Role role) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, role.getJcrUUID());
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ROLES_INFO, new HttpHeaders(), null, queryParams, InfoRoleDTO.class);
    }

}
