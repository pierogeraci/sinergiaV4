package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.RoleDefinition;
import it.hndigee.zoon.user.manager.model.dto.InfoRoleDefinitionDTO;
import it.hndigee.zoon.user.manager.model.dto.UpdateRoleDefinitionDTO;
import it.hndigee.zoon.user.manager.repository.RoleDefinitionRepository;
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
 * {@value ConstantsDoc#CLASS_ROLE_DEFINITION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class RoleDefinitionServiceImpl implements RoleDefinitionService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     * @param repository   {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public RoleDefinitionServiceImpl(RestTemplateB2B restTemplate, RoleDefinitionRepository repository) {
        this.restTemplate = restTemplate;
        this.repository = repository;
    }

    private final RestTemplateB2B restTemplate;

    private final RoleDefinitionRepository repository;

    @Override
    public RoleDefinition getByJcrUUIDAndIdOrganization(String jcrUUID, Long idOrganization) {
        return repository.getByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
    }

    @Override
    public InfoRoleDefinitionDTO getInfoByJcrUUID(String jcrUUID) {
        Long idOrganization = RequestContext.getContext().getFrameworkServerConfig().getIdOrganization();
        RoleDefinition roleDefinition = repository.getByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
        if (roleDefinition == null) {
            throw new NotFoundException();
        }
        return getInfo(roleDefinition);
    }

    @Override
    public InfoRoleDefinitionDTO getInfoById(Long id) {
        RoleDefinition roleDefinition = repository.getOne(id);
        return getInfo(roleDefinition);
    }

    private InfoRoleDefinitionDTO getInfo(RoleDefinition roleDefinition) {
        if (roleDefinition == null) {
            throw new NotFoundException();
        }
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, roleDefinition.getJcrUUID());
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ROLE_DEFINITIONS_INFO, new HttpHeaders(), null, queryParams, InfoRoleDefinitionDTO.class);
    }

    @Override
    @Transactional
    public RoleDefinition save(Long idOrganization, String syncSession, UpdateRoleDefinitionDTO updateRoleDefinitionDTO) {
        RoleDefinition roleDefinition = repository.getByJcrUUIDEqualsAndIdOrganizationEquals(updateRoleDefinitionDTO.getJcrUUID(), idOrganization);
        if (roleDefinition == null) {
            roleDefinition = new RoleDefinition();
        }
        roleDefinition.setJcrUUID(updateRoleDefinitionDTO.getJcrUUID());
        roleDefinition.setIdOrganization(idOrganization);
        roleDefinition.setSyncSession(syncSession);
        return repository.save(roleDefinition);
    }

    @Override
    @Transactional
    public Boolean delete(String jcrUUID, Long idOrganization) {
        RoleDefinition roleDefinition = repository.getByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
        if (roleDefinition == null) {
            throw new NotFoundException();
        }
        return delete(roleDefinition);
    }

    private Boolean deleteAll(List<RoleDefinition> roleDefinitionList) {
        Boolean response = Boolean.TRUE;
        for (RoleDefinition roleDefinition : roleDefinitionList) {
            response = response && delete(roleDefinition);
        }
        return response;
    }

    private Boolean delete(RoleDefinition roleDefinition) {
        repository.delete(roleDefinition);
        return Boolean.TRUE;
    }

    @Override
    @Transactional
    public Boolean sync(String tokenAdmin, Long idOrganization) {
        String syncSession = new Timestamp(new Date().getTime()).toString();
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(Constants.HEADER_TOKEN.getValue(), tokenAdmin);
        UpdateRoleDefinitionDTO[] updateRoleDefinitionDTOArray = restTemplate.getForObject(ConstantsUrl.Framework.GET_ROLE_DEFINITIONS_FOR_SYNC, requestHeaders, UpdateRoleDefinitionDTO[].class);

        if (updateRoleDefinitionDTOArray != null) {
            for (UpdateRoleDefinitionDTO updateRoleDefinitionDTO : updateRoleDefinitionDTOArray) {
                save(idOrganization, syncSession, updateRoleDefinitionDTO);

            }
        }
        List<RoleDefinition> roleDefinitionList = repository.getAllByIdOrganizationEqualsAndSyncSessionNot(idOrganization, syncSession);
        return deleteAll(roleDefinitionList);
    }
}
