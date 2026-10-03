package it.csa.sinergia.user.manager.repository;

import it.csa.sinergia.user.manager.model.UserOnline;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_USER_ON_LINE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserOnlineRepository extends BaseAbstractRepository<UserOnline, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idUser {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<UserOnline> getAllByIdUserEquals(Long idUser);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param username       {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param zoonClient     {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return UserOnline
     */
    @Query("SELECT uo FROM UserOnline uo WHERE uo.zoonClient = ?2 AND uo.idUser IN (SELECT usr.id FROM User usr WHERE usr.username = ?1 AND usr.idOrganization = ?3)")
    UserOnline getUserOnlineByUsernameEqualsAndZoonClientEqualsAndIdOrganization(String username, String zoonClient, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param appToken   {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param zoonClient {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param keySession {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return UserOnline
     */
    UserOnline getUserOnlineByAppTokenEqualsAndZoonClientEqualsAndKeySessionEquals(String appToken, String zoonClient, String keySession);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param username {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return UserOnline[]
     */
    @Query("SELECT uo FROM UserOnline uo WHERE uo.idUser IN (SELECT usr.id FROM User usr WHERE usr.username = ?1 AND usr.idOrganization = ?2)")
    List<UserOnline> getAllByUsernameEqualsAndIdOrganizationEquals(String username, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param zoonClient {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return UserOnline
     */
    UserOnline getUserOnlineByIdUserEqualsAndZoonClientEquals(Long idUser, String zoonClient);
}
