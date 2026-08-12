package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.User;
import it.hndigee.zoon.user.manager.model.UserOnline;
import it.hndigee.zoon.user.manager.model.dto.UserOnlineDTO;
import it.hndigee.zoon.user.manager.repository.UserOnlineRepository;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.exceptions.ConflictException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_USER_ON_LINE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class UserOnlineServiceImpl implements UserOnlineService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public UserOnlineServiceImpl(UserOnlineRepository repository) {
        this.repository = repository;
    }

    private final UserOnlineRepository repository;

    @Override
    public void createUserOnline(UserOnlineDTO objectDTO) {
        UserOnline objectBean = this.getUserOnlineByIdUserAndZoonClient(objectDTO.getIdUser(), objectDTO.getZoonClient());
        if (objectBean == null) {
            repository.save(this.setBeanFromDTO(objectDTO));
        } else {
            // Utenza già on-line
            throw new ConflictException();
        }
    }

    @Override
    public Boolean save(UserOnline object) {
        repository.save(object);
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteUserOnline(UserOnline objectBean) {
        repository.delete(objectBean);
        return Boolean.TRUE;
    }

    @Override
    public UserOnline getUserOnlineByUsernameAndZoonClientAndIdOrganization(String username, String zoonClient, Long idOrganization) {
        return repository.getUserOnlineByUsernameEqualsAndZoonClientEqualsAndIdOrganization(username, zoonClient, idOrganization);
    }

    @Override
    public UserOnline getUserOnlineByAppTokenEqualsAndZoonClientEqualsAndKeySessionEquals(String appToken, String zoonClient, String keySession) {
        return repository.getUserOnlineByAppTokenEqualsAndZoonClientEqualsAndKeySessionEquals(appToken, zoonClient, keySession);
    }

    @Override
    public List<UserOnline> getUsersOnlineByUsernameAndIdOrganization(String username, Long idOrganization) {
        return repository.getAllByUsernameEqualsAndIdOrganizationEquals(username, idOrganization);
    }

    private UserOnline getUserOnlineByIdUserAndZoonClient(Long idUser, String zoonClient) {
        return repository.getUserOnlineByIdUserEqualsAndZoonClientEquals(idUser, zoonClient);
    }

    @Override
    public Boolean deleteUser(User user) {
        List<UserOnline> userOnlineList = repository.getAllByIdUserEquals(user.getId());
        Boolean response = Boolean.TRUE;
        for (UserOnline userOnline : userOnlineList) {
            response = response && delete(userOnline);
        }
        return response;
    }

    private Boolean delete(UserOnline userOnline) {
        repository.delete(userOnline);
        return Boolean.TRUE;
    }

    private UserOnline setBeanFromDTO(UserOnlineDTO objectDTO) {
        UserOnline objectBean = new UserOnline();
        objectBean.setIdUser(objectDTO.getIdUser());
        objectBean.setAccessTime(objectDTO.getAccessTime());
        objectBean.setJcrToken(objectDTO.getJcrToken());
        objectBean.setAppToken(objectDTO.getAppToken());
        objectBean.setZoonClient(objectDTO.getZoonClient());
        objectBean.setKeySession(objectDTO.getKeySession());
        return objectBean;
    }

}
