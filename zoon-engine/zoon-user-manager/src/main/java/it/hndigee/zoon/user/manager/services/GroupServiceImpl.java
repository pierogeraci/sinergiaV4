package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.Group;
import it.hndigee.zoon.user.manager.model.dto.UpdateGroupDTO;
import it.hndigee.zoon.user.manager.repository.GroupRepository;
import it.hndigee.zoon.user.manager.utils.Constants;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsUrl;
import it.hndigee.zoon.user.manager.utils.RestTemplateB2B;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.Date;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_GROUP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class GroupServiceImpl implements GroupService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param repository   {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public GroupServiceImpl(GroupRepository repository, RestTemplateB2B restTemplate) {
        this.repository = repository;
        this.restTemplate = restTemplate;
    }

    private final GroupRepository repository;

    private final RestTemplateB2B restTemplate;

    @Override
    public Group getByJcrUUIDAndIdOrganization(String jcrUUID, Long idOrganization) {
        return repository.getGroupByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
    }

    @Override
    public Group save(Long idOrganization, String syncSession, UpdateGroupDTO updateGroupDTO) {
        Group group = repository.getGroupByJcrUUIDEqualsAndIdOrganizationEquals(updateGroupDTO.getJcrUUID(), idOrganization);
        if (group == null) {
            group = new Group();
        }
        group.setJcrUUID(updateGroupDTO.getJcrUUID());
        group.setIdOrganization(idOrganization);
        group.setSyncSession(syncSession);
        return repository.save(group);
    }

    @Override
    @Transactional
    public Boolean delete(String jcrUUID, Long idOrganization) {
        Group group = repository.getGroupByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
        if (group == null) {
            throw new NotFoundException();
        }
        return delete(group);
    }

    private Boolean delete(Group group) {
        repository.delete(group);
        return Boolean.TRUE;
    }

    private Boolean deleteAll(List<Group> groupList) {
        Boolean response = Boolean.TRUE;
        for (Group group : groupList) {
            response = response && delete(group);
        }
        return response;
    }

    @Override
    @Transactional
    public Boolean sync(String tokenAdmin, Long idOrganization) {
        String syncSession = new Timestamp(new Date().getTime()).toString();
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(Constants.HEADER_TOKEN.getValue(), tokenAdmin);
        UpdateGroupDTO[] updateGroupDTOArray = restTemplate.getForObject(ConstantsUrl.Framework.GET_GROUP_FOR_SYNC, requestHeaders, UpdateGroupDTO[].class);
        if (updateGroupDTOArray != null) {
            for (UpdateGroupDTO updateGroupDTO : updateGroupDTOArray) {
                save(idOrganization, syncSession, updateGroupDTO);

            }
        }
        List<Group> groupList = repository.getAllByIdOrganizationEqualsAndSyncSessionNot(idOrganization, syncSession);
        return deleteAll(groupList);
    }

}
