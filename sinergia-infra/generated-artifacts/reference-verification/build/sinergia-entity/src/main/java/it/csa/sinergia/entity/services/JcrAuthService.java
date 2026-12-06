package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_JCR_AUTH}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface JcrAuthService {

    /**
     * {@value ConstantsDoc#DOC_LOGIN_DOCUMENTALE}
     *
     * @param usernameAdmin {@value ConstantsDoc#DOC_USED_AUTH_DTO}
     * @param passwordAdmin {@value ConstantsDoc#DOC_USED_AUTH_DTO}
     * @return String
     */
    String loginJcrAuth(String usernameAdmin, String passwordAdmin);

    /**
     * {@value ConstantsDoc#DOC_LOGOUT_DOCUMENTALE}
     *
     */
    void logoutJcrAuth();
}
