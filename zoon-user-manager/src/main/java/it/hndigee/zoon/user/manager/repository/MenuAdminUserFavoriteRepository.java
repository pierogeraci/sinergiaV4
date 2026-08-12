package it.hndigee.zoon.user.manager.repository;

import it.hndigee.zoon.user.manager.model.ConfigMenuAdmin;
import it.hndigee.zoon.user.manager.model.MenuAdminUserFavorite;
import it.hndigee.zoon.user.manager.model.User;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_MENU_ADMIN_USER_FAVORITE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface MenuAdminUserFavoriteRepository extends BaseAbstractRepository<MenuAdminUserFavorite, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param configMenuAdmin {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param user            {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return MenuAdminUserFavorite
     */
    MenuAdminUserFavorite getByConfigMenuAdminAndUser(ConfigMenuAdmin configMenuAdmin, User user);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param user {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return MenuAdminUserFavorite
     */
    List<MenuAdminUserFavorite> getAllByUserEquals(User user);
}
