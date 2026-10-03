package it.csa.sinergia.user.manager.services;

import it.csa.sinergia.user.manager.model.User;
import it.csa.sinergia.user.manager.model.UserOnline;
import it.csa.sinergia.user.manager.model.dto.UserOnlineDTO;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_USER_ON_LINE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserOnlineService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param object {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return User
     */
    Boolean save(UserOnline object);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     */
    void createUserOnline(UserOnlineDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return Boolean
     */
    Boolean deleteUserOnline(UserOnline objectBean);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param username       {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param zoonClient     {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return UserOnline
     */
    UserOnline getUserOnlineByUsernameAndZoonClientAndIdOrganization(String username, String zoonClient, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param appToken   {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param zoonClient {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @param keySession {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return UserOnline
     */
    UserOnline getUserOnlineByAppTokenEqualsAndZoonClientEqualsAndKeySessionEquals(String appToken, String zoonClient, String keySession);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param username       {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return UserOnline[]
     */
    List<UserOnline> getUsersOnlineByUsernameAndIdOrganization(String username, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param user {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Boolean
     */
    Boolean deleteUser(User user);

}
