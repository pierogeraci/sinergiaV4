package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.User;
import it.hndigee.zoon.user.manager.model.dto.UpdateUserDTO;
import it.hndigee.zoon.user.manager.repository.UserRepository;
import it.hndigee.zoon.user.manager.utils.Constants;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsUrl;
import it.hndigee.zoon.user.manager.utils.RestTemplateB2B;
import it.hndigee.zoon.zoon_utils.exceptions.BadRequestException;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import it.hndigee.zoon.zoon_utils.model.FileDTO;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;

import java.sql.Timestamp;
import java.util.Base64;
import java.util.Date;
import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_USER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class UserServiceImpl implements UserService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param repository   {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public UserServiceImpl(UserRepository repository, RestTemplateB2B restTemplate) {
        this.repository = repository;
        this.restTemplate = restTemplate;
    }

    private final UserRepository repository;

    private final RestTemplateB2B restTemplate;

    @Autowired
    UserOnlineService userOnlineService;

    @Autowired
    UserProfileNotificationService userProfileNotificationService;

    @Autowired
    AppService appService;

    @Autowired
    ConfigMenuAdminService configMenuAdminService;

    @Override
    public User getUserByPK(Long id) {
        return repository.getOne(id);
    }

    @Override
    public User getByJcrUUIDAndIdOrganization(String jcrUUID, Long idOrganization) {
        return repository.getUserByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
    }

    @Override
    public User save(Long idOrganization, String syncSession, UpdateUserDTO updateUserDTO) {
        User user = repository.getUserByJcrUUIDEqualsAndIdOrganizationEquals(updateUserDTO.getJcrUUID(), idOrganization);
        if (user == null) {
            user = new User();
        }
        user.setJcrUUID(updateUserDTO.getJcrUUID());
        user.setUsername(updateUserDTO.getUsername());
        user.setEmailAddress(updateUserDTO.getEmailAddress());
        user.setIdOrganization(idOrganization);
        user.setSyncSession(syncSession);
        user.setFirstName(updateUserDTO.getFirstName());
        user.setLastName(updateUserDTO.getLastName());
        return repository.save(user);
    }

    @Override
    public Boolean delete(String jcrUUID, Long idOrganization) {
        User user = repository.getUserByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
        if (user == null) {
            throw new NotFoundException();
        }
        return delete(user);
    }

    private Boolean delete(User user) {
        Boolean response = userOnlineService.deleteUser(user);
        response = response && userProfileNotificationService.deleteUser(user);
        response = response && appService.deleteUser(user);
        response = response && configMenuAdminService.deleteUser(user);
        if (response) {
            repository.delete(user);
        }
        return response;
    }

    private Boolean deleteAll(List<User> userList) {
        Boolean response = Boolean.TRUE;
        for (User user : userList) {
            response = response && delete(user);
        }
        return response;
    }

    @Override
    public User getUserByEmailAndIdOrganization(String emailAddress, Long idOrganization) {
        List<User> userList = repository.getAllByEmailAddressEqualsAndIdOrganizationEquals(emailAddress, idOrganization);
        if (ObjectUtils.isEmpty(userList)) {
            throw new NotFoundException();
        }
        if (userList.size() != 1) {
            throw new BadRequestException("There are too many users for organization: " + idOrganization + " and emailAddress: " + emailAddress);
        }
        return userList.get(0);
    }

    @Override
    public User getUserByUsernameAndIdOrganization(String username, Long idOrganization) {
        return repository.getUserByUsernameEqualsAndIdOrganizationEquals(username, idOrganization);
    }

    @Override
    public User saveAvatar(FileDTO fileDTO) {
        User user = repository.findById(RequestContext.getContext().getAuthInfo().getIdUser()).orElse(null);
        if (user == null) {
            throw new NotFoundException();
        }
        // Registro l'immagine in String Base64
        user.setFileAvatar(new String(Base64.getEncoder().encode(fileDTO.getFileContent())));
        user.setExtensionFileAvatar(fileDTO.getExtension());
        user.setNameFileAvatar(fileDTO.getName());
        user = repository.save(user);
        return user;
    }

    @Override
    @Transactional
    public Boolean sync(String tokenAdmin, Long idOrganization) {
        String syncSession = new Timestamp(new Date().getTime()).toString();
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(Constants.HEADER_TOKEN.getValue(), tokenAdmin);
        UpdateUserDTO[] updateUserDTOArray = restTemplate.getForObject(ConstantsUrl.Framework.GET_USER_FOR_SYNC, requestHeaders, UpdateUserDTO[].class);

        if (updateUserDTOArray != null) {
            for (UpdateUserDTO updateUserDTO : updateUserDTOArray) {
                if (updateUserDTO.getEmailAddress() != null && !updateUserDTO.getEmailAddress().equals("")) {
                    save(idOrganization, syncSession, updateUserDTO);
                }
            }
        }
        List<User> userList = repository.getAllByIdOrganizationEqualsAndSyncSessionNot(idOrganization, syncSession);
        return deleteAll(userList);
    }

}
